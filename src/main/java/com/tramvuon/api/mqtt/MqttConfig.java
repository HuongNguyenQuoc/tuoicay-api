package com.tramvuon.api.mqtt;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

import javax.net.ssl.SSLSocketFactory;

@Configuration
@ConditionalOnProperty(prefix = "app.mqtt", name = "enabled", havingValue = "true")
public class MqttConfig {

    @Bean
    public MqttClient mqttClient(MqttProperties props) throws MqttException {
        Assert.isTrue(props.brokerUrl() != null && props.brokerUrl().startsWith("ssl://"),
                "MQTT_BROKER_URL must start with ssl://");
        Assert.hasText(props.clientId(), "MQTT_CLIENT_ID is required");
        Assert.hasText(props.topicPrefix(), "MQTT_TOPIC_PREFIX is required");
        return new MqttClient(props.brokerUrl(), props.clientId(), new MemoryPersistence());
    }

    @Bean
    public MqttConnectOptions mqttConnectOptions(SSLSocketFactory mqttSocketFactory) {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setSocketFactory(mqttSocketFactory);
        options.setHttpsHostnameVerificationEnabled(true);
        options.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1_1);
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(30);

        return options;
    }
}
