package com.tramvuon.api.device;

import jakarta.validation.constraints.*;

public record DeviceRequest(
        @NotBlank @Size(max = 100) String name,

        @NotBlank @Size(max = 255) String mqttHost,

        @NotNull @Min(1) @Max(65535) Integer mqttPort,

        @NotBlank @Size(max = 100)
        @Pattern(regexp = "[A-Za-z0-9_-]+(/[A-Za-z0-9_-]+)*")
        String topicPrefix
) {
}

