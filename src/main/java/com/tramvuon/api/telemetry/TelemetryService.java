package com.tramvuon.api.telemetry;

import com.tramvuon.api.device.Device;
import com.tramvuon.api.device.DeviceRepository;
import com.tramvuon.api.sse.SseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalTime;

@Service
public class TelemetryService {

    private static final Logger log = LoggerFactory.getLogger(TelemetryService.class);

    private final DeviceRepository deviceRepository;
    private final SensorReadingRepository sensorReadingRepository;
    private final JsonMapper jsonMapper;
    private final SseService sseService;

    public TelemetryService(DeviceRepository deviceRepository,
                            SensorReadingRepository sensorReadingRepository,
                            JsonMapper jsonMapper,
                            SseService sseService) {
        this.deviceRepository = deviceRepository;
        this.sensorReadingRepository = sensorReadingRepository;
        this.jsonMapper = jsonMapper;
        this.sseService = sseService;
    }

    @Transactional
    public void saveTelemetry(String topicPrefix, String payload) {
        Device device = deviceRepository.findByTopicPrefix(topicPrefix).orElse(null);
        if (device == null) {
            return;
        }

        JsonNode json;
        try {
            json = jsonMapper.readTree(payload);
        } catch (JacksonException e) {
            log.warn("Invalid telemetry JSON from {}: {}", topicPrefix, e.getOriginalMessage());
            return;
        }

        if (!json.hasNonNull("moisture")) {
            log.warn("Telemetry JSON from {} missing required field 'moisture'", topicPrefix);
            return;
        }

        SensorReading reading = new SensorReading(device.getId(), payload);
        reading.setMoisture((short) json.path("moisture").asInt());
        reading.setSoilRaw((short) json.path("soil_raw").asInt());
        reading.setSoilFault(json.path("soil_fault").asBoolean());
        reading.setTemperature(floatOrNull(json, "temperature"));
        reading.setAirHumidity(floatOrNull(json, "air_humidity"));
        reading.setLux(json.path("lux").asInt());
        reading.setTankLevel(json.hasNonNull("tank_level") ? (short) json.get("tank_level").asInt() : null);
        reading.setTankEmpty(json.path("tank_empty").asBoolean());
        reading.setPump(json.path("pump").asBoolean());
        reading.setPumpState(json.path("pump_state").asString("off"));
        reading.setPulses((short) json.path("pulses").asInt());
        reading.setMist(json.path("mist").asBoolean());
        reading.setMistMode((short) json.path("mist_mode").asInt());
        reading.setMistReason(json.path("mist_reason").asString("waiting"));
        reading.setDeviceTime(json.hasNonNull("time") ? LocalTime.parse(json.get("time").asString()) : null);
        reading.setUptimeS(json.path("uptime_s").asInt());

        sensorReadingRepository.save(reading);
        device.setLastSeenAt(reading.getRecordedAt());
        sseService.sendToUser(device.getUserId(), "telemetry", SensorReadingResponse.from(reading));
    }

    @Transactional(readOnly = true)
    public SensorReadingResponse getLatest(Integer userId, Integer deviceId) {
        if (deviceRepository.findByIdAndUserId(deviceId, userId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Device not found");
        }
        return sensorReadingRepository.findFirstByDeviceIdOrderByRecordedAtDesc(deviceId)
                .map(SensorReadingResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No readings yet available"));
    }

    private static Float floatOrNull(JsonNode json, String field) {
        return json.hasNonNull(field) ? (float) json.get(field).asDouble() : null;
    }
}
