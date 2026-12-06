package com.tramvuon.api.settings;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.Set;

@Service
public class SettingsService {

    private static final Set<String> ALLOWED_CROPS = Set.of("tomato", "potato", "pepper");

    private final UserSettingsRepository userSettingsRepository;

    public SettingsService(UserSettingsRepository userSettingsRepository) {
        this.userSettingsRepository = userSettingsRepository;
    }

    @Transactional(readOnly = true)
    public SettingsResponse get(Integer userId) {
         return SettingsResponse.from(findSettings(userId));
    }

    @Transactional
    public SettingsResponse update(Integer userId, SettingsUpdateRequest request) {
        checkRules(request);

        UserSettings settings = findSettings(userId);
        settings.setAutoEnabled(request.autoEnabled());
        settings.setScheduleMode(request.scheduleMode());
        settings.setScheduleTimes(Arrays.stream(request.scheduleTimes())
                .distinct().sorted().toArray(LocalTime[]::new)
        );
        settings.setIntervalMinutes(request.intervalMinutes());
        settings.setCropsEnabled(Arrays.stream(request.cropsEnabled())
                .distinct().toArray(String[]::new));
        settings.setDiseaseThreshold(request.diseaseThreshold());
        settings.setSuspectThreshold(request.suspectThreshold());
        settings.setMinVotes(request.minVotes());
        settings.setDarkMaxBrightness(request.darkMaxBrightness());
        settings.setNotifySound(request.notifySound());
        settings.setNotifyBrowser(request.notifyBrowser());
        settings.setNotifyEmail(request.notifyEmail());
        settings.setEmailTime(request.emailTime());

        return SettingsResponse.from(settings);
    }

    private UserSettings findSettings(Integer userId) {
        return userSettingsRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Settings not found"));
    }

    private void checkRules(SettingsUpdateRequest request) {
        if (request.suspectThreshold() >= request.diseaseThreshold()) {
            throw badRequest("suspectThreshold must be smaller than diseaseThreshold");
        }
        for (String crop : request.cropsEnabled()) {
            if (crop == null || !ALLOWED_CROPS.contains(crop)) {
                throw badRequest("Unknown crop: " + crop);
            }
        }
        for (LocalTime time : request.scheduleTimes()) {
            if (time == null) {
                throw badRequest("scheduleTimes must not contain null");
            }
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
