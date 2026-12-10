package com.tramvuon.api.mqtt;

import org.springframework.util.StringUtils;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "app.mqtt", name = "enabled", havingValue = "true")
public class MqttConfig {

    @Bean
    public MqttClient mqttClient(MqttProperties props) throws MqttException {
        return new MqttClient(props.brokerUrl(), props.clientId(), new MemoryPersistence());
    }

    @Bean
    public MqttConnectOptions mqttConnectOptions(MqttProperties props) {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(30);

        if (StringUtils.hasText(props.username())) {
            options.setUserName(props.username());
            if (StringUtils.hasText(props.password())) {
                options.setPassword(props.password().toCharArray());
            }
        }
        return options;
    }
}
