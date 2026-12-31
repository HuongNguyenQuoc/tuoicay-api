package com.tramvuon.api.analysis;

import com.tramvuon.api.ai.AiClient;
import com.tramvuon.api.ai.AiException;
import com.tramvuon.api.ai.AiLeaf;
import com.tramvuon.api.ai.AiResult;
import com.tramvuon.api.command.CommandResponse;
import com.tramvuon.api.command.CommandService;
import com.tramvuon.api.command.DeviceCommandRepository;
import com.tramvuon.api.device.Device;
import com.tramvuon.api.device.DeviceRepository;
import com.tramvuon.api.settings.UserSettings;
import com.tramvuon.api.settings.UserSettingsRepository;
import com.tramvuon.api.sse.SseService;
import com.tramvuon.api.storage.ImageStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Photo → AI → rules → DB → Pico + browser.
 *
 * <pre>
 * analyze()                      (no transaction: slow work must not hold a DB connection)
 *   1. check device owner        404 if not yours
 *   2. save image                image_path = 2026/12/16/uuid.jpg
 *   3. ask the AI                mock or http        (fails → delete image, 400/502)
 *   4. apply user rules          DiagnosisRules
 *   5. save rows                 1 transaction: analyses + leaf_detections
 *   6. tell the Pico             MIST:n + AI:l1|l2   (after commit, linked by analysis_id)
 *   7. tell the browser          SSE "analysis"
 * </pre>
 */
@Service
public class AnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);

    private final AnalysisRepository analysisRepository;
    private final LeafDetectionRepository leafDetectionRepository;
    private final DiseaseClassRepository diseaseClassRepository;
    private final ModelVersionRepository modelVersionRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final DeviceRepository deviceRepository;
    private final DeviceCommandRepository deviceCommandRepository;
    private final CommandService commandService;
    private final ImageStorage storage;
    private final AiClient aiClient;
    private final SseService sseService;
    private final JsonMapper jsonMapper;
    private final TransactionTemplate tx;

    public AnalysisService(AnalysisRepository analysisRepository,
                           LeafDetectionRepository leafDetectionRepository,
                           DiseaseClassRepository diseaseClassRepository,
                           ModelVersionRepository modelVersionRepository,
                           UserSettingsRepository userSettingsRepository,
                           DeviceRepository deviceRepository,
                           DeviceCommandRepository deviceCommandRepository,
                           CommandService commandService,
                           ImageStorage storage,
                           AiClient aiClient,
                           SseService sseService,
                           JsonMapper jsonMapper,
                           TransactionTemplate tx) {
        this.analysisRepository = analysisRepository;
        this.leafDetectionRepository = leafDetectionRepository;
        this.diseaseClassRepository = diseaseClassRepository;
        this.modelVersionRepository = modelVersionRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.deviceRepository = deviceRepository;
        this.deviceCommandRepository = deviceCommandRepository;
        this.commandService = commandService;
        this.storage = storage;
        this.aiClient = aiClient;
        this.sseService = sseService;
        this.jsonMapper = jsonMapper;
        this.tx = tx;
    }

    /**
     * @param deviceId  optional: the Pico that should show the result and change its mist mode
     * @param extension "jpg" or "png" (already checked by the controller)
     * @param source    upload | webcam | sample | schedule
     */
    public AnalysisResponse analyze(Integer userId, Integer deviceId, byte[] image, String extension, String source) {
        Device device = deviceId == null ? null : deviceRepository.findByIdAndUserId(deviceId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Device not found"));

        String imagePath = storage.save(image, extension);
        long start = System.currentTimeMillis();
        Analysis analysis;
        Map<String, DiseaseClass> classes;
        DiagnosisRules.Diagnosis d;
        try {
            AiResult ai = aiClient.analyze(image, "photo." + extension);
            classes = classesByCode();
            DiagnosisRules.Thresholds thresholds = thresholds(userId);
            d = DiagnosisRules.diagnose(ai, thresholds, classes.values());
            int durationMs = (int) (System.currentTimeMillis() - start);
            analysis = tx.execute(_ -> save(userId, deviceId, source, imagePath, ai, d, thresholds, durationMs));
        } catch (AiException e) {
            storage.delete(imagePath);
            throw new ResponseStatusException(e.isBadImage() ? HttpStatus.BAD_REQUEST : HttpStatus.BAD_GATEWAY,
                    e.getMessage());
        } catch (RuntimeException e) {
            storage.delete(imagePath);
            throw e;
        }
        log.info("Analysis {} for user {}: {} {} → LCD \"{}|{}\" mist {}", analysis.getId(), userId,
                d.status(), d.level(), d.lcdLine1(), d.lcdLine2(), d.mistMode());

        // After commit (outside the transaction) → a fast ACK from the Pico always finds the command row
        if (device != null) {
            if (d.mistMode() != DiagnosisRules.MIST_KEEP) {
                commandService.sendSystemCommand(device, analysis.getId(), "MIST:" + d.mistMode());
            }
            commandService.sendSystemCommand(device, analysis.getId(), "AI:" + d.lcdLine1() + "|" + d.lcdLine2());
        }

        AnalysisResponse response = toResponse(analysis, classes);
        sseService.sendToUser(userId, "analysis", response);
        return response;
    }

    @Transactional(readOnly = true)
    public List<AnalysisResponse> list(Integer userId, Integer deviceId) {
        List<Analysis> rows = deviceId == null
                ? analysisRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId)
                : analysisRepository.findTop50ByUserIdAndDeviceIdOrderByCreatedAtDesc(userId, deviceId);
        Map<String, DiseaseClass> classes = classesByCode();
        return rows.stream()
                .map(a -> AnalysisResponse.from(a, diseaseOf(a, classes), null, null))
                .toList();
    }

    @Transactional(readOnly = true)
    public AnalysisResponse get(Integer userId, Integer id) {
        return toResponse(findOwned(userId, id), classesByCode());
    }

    // Complete the ownership lookup before any potentially slow storage read.
    public Resource image(Integer userId, Integer id) {
        Resource resource = storage.load(findOwned(userId, id).getImagePath());
        if (!resource.exists()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image file not found");
        }
        return resource;
    }

    private Analysis save(Integer userId, Integer deviceId, String source, String imagePath, AiResult ai,
                          DiagnosisRules.Diagnosis d, DiagnosisRules.Thresholds thresholds, int durationMs) {
        ModelVersion model = modelVersion(ai);

        Analysis a = new Analysis(userId, deviceId, model.getId(), source, imagePath);
        a.setWidth(ai.width());
        a.setHeight(ai.height());
        a.setBrightness(ai.brightness());
        a.setStatus(d.status());
        a.setLevel(d.level());
        a.setDiseaseClass(d.diseaseClass());
        a.setDiseaseProb(d.diseaseProb());
        a.setDiseaseClassProb(d.diseaseClassProb());
        a.setHealthyClass(d.healthyClass());
        a.setLeavesFound((short) ai.leavesFound());
        a.setLcdLine1(d.lcdLine1());
        a.setLcdLine2(d.lcdLine2());
        a.setMistMode(d.mistMode());
        a.setThresholds(jsonMapper.writeValueAsString(thresholds));
        a.setDurationMs(durationMs);
        analysisRepository.save(a);

        int index = 0;
        for (DiagnosisRules.LeafVerdict v : d.leaves()) {
            AiLeaf leaf = v.leaf();
            leafDetectionRepository.save(new LeafDetection(a.getId(), index++,
                    leaf.x1(), leaf.y1(), leaf.x2(), leaf.y2(), leaf.score(),
                    v.diseaseProb(), v.level(), v.diseaseClass(), v.diseaseClassProb()));
        }
        return a;
    }

    /** First time we see a model version (e.g. "mock-1") → create its row. */
    private ModelVersion modelVersion(AiResult ai) {
        String version = ai.modelVersion() == null || ai.modelVersion().isBlank() ? "unknown" : ai.modelVersion();
        return modelVersionRepository.findByVersion(version)
                .orElseGet(() -> {
                    int numClasses = ai.leaves() == null || ai.leaves().isEmpty() || ai.leaves().getFirst().probs() == null
                            ? 15 : ai.leaves().getFirst().probs().size();
                    return modelVersionRepository.save(new ModelVersion(version, numClasses, "auto-created"));
                });
    }

    private DiagnosisRules.Thresholds thresholds(Integer userId) {
        UserSettings s = userSettingsRepository.findById(userId).orElse(null);
        if (s == null) {   // should not happen (created at register), use the defaults from the schema
            return new DiagnosisRules.Thresholds(0.9f, 0.6f, 2, 35f, List.of("tomato", "potato", "pepper"));
        }
        return new DiagnosisRules.Thresholds(s.getDiseaseThreshold(), s.getSuspectThreshold(), s.getMinVotes(),
                s.getDarkMaxBrightness(), List.of(s.getCropsEnabled()));
    }

    private AnalysisResponse toResponse(Analysis a, Map<String, DiseaseClass> classes) {
        List<LeafDetectionResponse> leaves = leafDetectionRepository.findByAnalysisIdOrderByLeafIndexAsc(a.getId())
                .stream().map(LeafDetectionResponse::from).toList();
        List<CommandResponse> commands = deviceCommandRepository.findByAnalysisIdOrderByIdAsc(a.getId())
                .stream().map(CommandResponse::from).toList();
        return AnalysisResponse.from(a, diseaseOf(a, classes), leaves, commands);
    }

    /** The disease to show: only when the plant is suspect/diseased. */
    private static DiseaseClass diseaseOf(Analysis a, Map<String, DiseaseClass> classes) {
        if (a.getLevel() == null || a.getLevel().equals(DiagnosisRules.HEALTHY)) {
            return null;
        }
        return classes.get(a.getDiseaseClass());
    }

    private Analysis findOwned(Integer userId, Integer id) {
        return analysisRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Analysis not found"));
    }

    private Map<String, DiseaseClass> classesByCode() {
        return diseaseClassRepository.findAll().stream()
                .collect(Collectors.toMap(DiseaseClass::getCode, Function.identity()));
    }
}
