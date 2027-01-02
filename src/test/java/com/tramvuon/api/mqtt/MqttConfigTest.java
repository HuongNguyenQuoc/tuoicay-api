package com.tramvuon.api.mqtt;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import javax.net.ssl.SSLSocketFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class MqttConfigTest {

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(MqttProperties.class)
    static class PropertiesConfig {}

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfig.class, MqttConfig.class)
            .withPropertyValues("app.mqtt.enabled=true",
                    "app.mqtt.broker-url=ssl://broker.example.com:8883",
                    "app.mqtt.client-id=backend-test",
                    "app.mqtt.topic-prefix=tuoicaytt/test-device");

    @Test
    void disabledMqttDoesNotLoadCertificatesOrCreateClient() {
        context.withUserConfiguration(MqttTlsConfig.class)
                .withPropertyValues("app.mqtt.enabled=false")
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx).doesNotHaveBean(SSLSocketFactory.class);
                    assertThat(ctx).doesNotHaveBean(MqttClient.class);
                    assertThat(ctx).doesNotHaveBean(MqttConnectOptions.class);
                });
    }

    @Test
    void pahoUsesProvidedTlsFactoryAndVerifiesBrokerHostname() {
        var factory = mock(SSLSocketFactory.class);
        context.withBean(SSLSocketFactory.class, () -> factory)
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    var options = ctx.getBean(MqttConnectOptions.class);
                    assertThat(options.getSocketFactory()).isSameAs(factory);
                    assertThat(options.isHttpsHostnameVerificationEnabled()).isTrue();
                    assertThat(options.getMqttVersion()).isEqualTo(MqttConnectOptions.MQTT_VERSION_3_1_1);
                    assertThat(options.getUserName()).isNull();
                    assertThat(options.getPassword()).isNull();
                    assertThat(options.isAutomaticReconnect()).isTrue();
                    var client = ctx.getBean(MqttClient.class);
                    assertThat(client.getClientId()).isEqualTo("backend-test");
                    assertThat(client.isConnected()).isFalse();
                    assertThat(ctx.getBean(MqttProperties.class).subscribeTopic())
                            .isEqualTo("tuoicaytt/test-device/telemetry");
                });
    }

    @Test
    void rejectsPlaintextBroker() {
        context.withPropertyValues("app.mqtt.broker-url=tcp://broker.example.com:1883")
                .withBean(SSLSocketFactory.class, () -> mock(SSLSocketFactory.class))
                .run(ctx -> assertThat(ctx.getStartupFailure())
                        .hasRootCauseMessage("MQTT_BROKER_URL must start with ssl://"));
    }

    @Test
    void enabledMqttRequiresCertificatePaths() {
        context.withUserConfiguration(MqttTlsConfig.class)
                .withPropertyValues("app.mqtt.certificate-path=")
                .run(ctx -> assertThat(ctx.getStartupFailure())
                        .hasRootCauseMessage("Missing MQTT certificate or key path"));
    }
}
