package com.tramvuon.api.mqtt;

public record MqttProperties(
        boolean enabled,
        String brokerUrl,
        String clientId,
        String username,
        String password,
        String subscribeTopic
) {
}
