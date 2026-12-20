package com.tramvuon.api.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

/** Real AI: POST multipart "image" to tuoicay-ai (FastAPI) at {app.ai.url}/predict → AiResult JSON. */
@Component
@ConditionalOnProperty(prefix = "app.ai", name = "mode", havingValue = "http", matchIfMissing = true)
public class HttpAiClient implements AiClient {

    private final RestClient restClient;

    public HttpAiClient(@Value("${app.ai.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(60));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public AiResult analyze(byte[] image, String filename) {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("image", new ByteArrayResource(image) {
            @Override
            public String getFilename() {
                return filename;
            }
        });
        try {
            AiResult result = restClient.post()
                    .uri("/predict")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(parts)
                    .retrieve()
                    .body(AiResult.class);
            if (result == null) {
                throw new AiException("AI service returned an empty response", false);
            }
            return result;
        } catch (HttpClientErrorException e) {
            // 4xx from the AI = it could not use the photo
            throw new AiException("AI rejected the image: " + e.getStatusText(), true);
        } catch (RestClientException e) {
            throw new AiException("AI service unavailable: " + e.getMessage(), false);
        }
    }
}
