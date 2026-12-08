package com.tramvuon.api.device;

import java.time.Instant;

public record DeviceResponse(
        Integer id,
        String name,
        String mqttHost,
        int mqttPort,
        String topicPrefix,
        short mistMode,
        Instant lastSeenAt
) {
    public static DeviceResponse from(Device device) {
        return new DeviceResponse(
                device.getId(),
                device.getName(),
                device.getMqttHost(),
                device.getMqttPort(),
                device.getTopicPrefix(),
                device.getMistMode(),
                device.getLastSeenAt()
        );
    }
}
