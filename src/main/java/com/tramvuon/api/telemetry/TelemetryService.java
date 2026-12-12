package com.tramvuon.api.telemetry;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tramvuon.api.device.Device;
import com.tramvuon.api.device.DeviceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;

@Service
public class TelemetryService {

    private static final Logger log = LoggerFactory.getLogger(TelemetryService.class);

    private final DeviceRepository deviceRepository;
    private final SensorReadingRepository sensorReadingRepository;
    private final ObjectMapper objectMapper;

    public TelemetryService(DeviceRepository deviceRepository,
                            SensorReadingRepository sensorReadingRepository,
                            ObjectMapper objectMapper) {
        this.deviceRepository = deviceRepository;
        this.sensorReadingRepository = sensorReadingRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void saveTelemetry(String topicPrefix, String payload) {
        Device device = deviceRepository.findByTopicPrefix(topicPrefix).orElse(null);
        if (device == null) {
            return;
        }

        JsonNode json;
        try {
            json = objectMapper.readTree(payload);
        } catch (JsonProcessingException e) {
            log.warn("Invalid telemetry JSON from {}: {}", topicPrefix, e.getOriginalMessage());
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
        reading.setPumpState(json.path("pump_state").asText("off"));
        reading.setPulses((short) json.path("pulses").asInt());
        reading.setMist(json.path("mist").asBoolean());
        reading.setMistMode((short) json.path("mist_mode").asInt());
        reading.setMistReason(json.path("mist_reason").asText("waiting"));
        reading.setDeviceTime(json.hasNonNull("time") ? LocalTime.parse(json.get("time").asText()) : null);
        reading.setUptimeS(json.path("uptime_s").asInt());

        sensorReadingRepository.save(reading);
        device.setLastSeenAt(reading.getRecordedAt());
    }

    private static Float floatOrNull(JsonNode json, String field) {
        return json.hasNonNull(field) ? (float) json.get(field).asDouble() : null;
    }
}
