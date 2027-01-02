package com.tramvuon.api.mqtt;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.ssl.pem.PemSslStoreBundle;
import org.springframework.boot.ssl.pem.PemSslStoreDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.net.ssl.SSLSocketFactory;
import java.nio.file.Path;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "app.mqtt", name = "enabled", havingValue = "true")
public class MqttTlsConfig {

    @Bean
    public SSLSocketFactory mqttSocketFactory(MqttProperties props) {
        var client = PemSslStoreDetails
                .forCertificate(fileUri(props.certificatePath()))
                .withPrivateKey(fileUri(props.privateKeyPath()));

        var ca = PemSslStoreDetails.forCertificate(fileUri(props.caPath()));
        var stores = new PemSslStoreBundle(client, ca);

        return SslBundle.of(stores).createSslContext().getSocketFactory();
    }

    private static String fileUri(String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Missing MQTT certificate or key path");
        }
        return Path.of(path).toUri().toString();
    }
}
