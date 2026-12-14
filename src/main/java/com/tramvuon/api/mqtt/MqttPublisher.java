package com.tramvuon.api.mqtt;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Component
public class MqttPublisher {

    private static final Logger log = LoggerFactory.getLogger(MqttPublisher.class);

    private final MqttClient client;

    public MqttPublisher(Optional<MqttClient> client) {
        this.client = client.orElse(null);
    }

    public void publish(String topic, String payload) {
        if (client == null || !client.isConnected()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MQTT client not connected, cannot publish to " + topic);
        }

        MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
        message.setQos(1);
        message.setRetained(false);

        try {
            client.publish(topic, message);
            log.info("MQTT published to {}: {}", topic, payload);
        } catch (MqttException e) {
            log.error("MQTT publish to {} failed: {}", topic, e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Failed to publish MQTT message");
        }
    }
}
