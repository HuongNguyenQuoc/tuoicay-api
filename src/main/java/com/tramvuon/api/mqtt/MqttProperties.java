package com.tramvuon.api.mqtt;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.mqtt")
public record MqttProperties(
        boolean enabled,
        String brokerUrl,
        String clientId,
        String topicPrefix,
        String caPath,
        String certificatePath,
        String privateKeyPath
) {
    public String subscribeTopic() {
        return topicPrefix + "/telemetry";
    }
}
