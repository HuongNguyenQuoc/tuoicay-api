package com.tramvuon.api.telemetry;

import java.time.Instant;
import java.time.LocalTime;

public record SensorReadingResponse(
        Integer id,
        Integer deviceId,
        Instant recordedAt,
        short moisture,
        short soilRaw,
        boolean soilFault,
        Float temperature,
        Float airHumidity,
        int lux,
        Short tankLevel,
        boolean tankEmpty,
        boolean pump,
        String pumpState,
        short pulses,
        boolean mist,
        short mistMode,
        String mistReason,
        LocalTime deviceTime,
        int uptimeS

) {
    public static SensorReadingResponse from(SensorReading reading) {
        return new SensorReadingResponse(
                reading.getId(),
                reading.getDeviceId(),
                reading.getRecordedAt(),
                reading.getMoisture(),
                reading.getSoilRaw(),
                reading.isSoilFault(),
                reading.getTemperature(),
                reading.getAirHumidity(),
                reading.getLux(),
                reading.getTankLevel(),
                reading.isTankEmpty(),
                reading.isPump(),
                reading.getPumpState(),
                reading.getPulses(),
                reading.isMist(),
                reading.getMistMode(),
                reading.getMistReason(),
                reading.getDeviceTime(),
                reading.getUptimeS()
        );
    }
}
