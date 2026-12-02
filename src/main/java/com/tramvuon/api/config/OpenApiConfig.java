package com.tramvuon.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI tramVuonOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Trạm Vườn API")
                        .description("Backend giám sát vườn, điều khiển phun sương IoT và chẩn đoán bệnh lá cây trồng")
                        .version("0.1.0"));
    }
}