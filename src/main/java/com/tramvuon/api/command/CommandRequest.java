package com.tramvuon.api.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommandRequest(
        @NotBlank @Size(max = 90) String command
) {
}
