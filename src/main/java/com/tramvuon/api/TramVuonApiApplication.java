package com.tramvuon.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TramVuonApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TramVuonApiApplication.class, args);
    }
}
