package com.tramvuon.api.mqtt;

import com.tramvuon.api.command.CommandService;
import com.tramvuon.api.device.DeviceStatusService;
import com.tramvuon.api.telemetry.TelemetryService;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.*;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;

@Component
@ConditionalOnProperty(prefix = "app.mqtt", name = "enabled", havingValue = "true")
public class MqttConnector implements MqttCallbackExtended {

    private static final Logger log = LoggerFactory.getLogger(MqttConnector.class);

    private final MqttClient client;
    private final MqttConnectOptions options;
    private final MqttProperties props;
    private final TelemetryService telemetryService;
    private final CommandService commandService;
    private final DeviceStatusService deviceStatusService;

    public MqttConnector(MqttClient client, MqttConnectOptions options, MqttProperties props,
                         TelemetryService telemetryService,
                         CommandService commandService,
                         DeviceStatusService deviceStatusService) {
        this.client = client;
        this.options = options;
        this.props = props;
        this.telemetryService = telemetryService;
        this.commandService = commandService;
        this.deviceStatusService = deviceStatusService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void connect() {
        client.setCallback(this);
        try {
            client.connect(options);
        } catch (MqttException e) {
            log.error("MQTT connect to {} failed: {}", props.brokerUrl(), e.getMessage());
        }
    }

    @Override
    public void connectComplete(boolean reconnect, String serverURI) {
        log.info("MQTT {} to {}", reconnect ? "reconnected" : "connected", serverURI);
        CompletableFuture.runAsync(this::subscribe);
    }

    private void subscribe() {
        try {
            client.subscribe(props.subscribeTopic(), 0);
            log.info("MQTT subscribed to {}", props.subscribeTopic());
        } catch (MqttException e) {
            log.error("MQTT subscribe to {} failed: {}", props.subscribeTopic(), e.getMessage());
        }
    }

    @Override
    public void connectionLost(Throwable cause) {
        log.warn("MQTT connection lost: {}", cause.getMessage());
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        String payload = new String(message.getPayload(), StandardCharsets.UTF_8);

        int slash = topic.lastIndexOf('/');
        if (slash < 0) {
            return;
        }
        String prefix = topic.substring(0, slash);
        String type = topic.substring(slash + 1);

        try {
            switch (type) {
                case "telemetry" -> telemetryService.saveTelemetry(prefix, payload);
                case "ack" -> commandService.handleAck(prefix, payload);
                case "status" -> deviceStatusService.handleStatus(prefix, payload);
                default -> { }
            }
        } catch (RuntimeException e) {
            log.error("MQTT failed to process message from {}: {}", topic, e.getMessage());
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
    }

    @PreDestroy
    public void disconnect() {
        try {
            if (client.isConnected()) {
                client.disconnect();
                log.info("MQTT disconnected");
            }
        } catch (MqttException e) {
            log.warn("MQTT disconnect failed: {}", e.getMessage());
        }
    }
}
