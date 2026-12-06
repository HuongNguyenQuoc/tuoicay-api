package com.tramvuon.api.settings;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record SettingsUpdateRequest(
        @NotNull Boolean autoEnabled,

        @NotNull @Pattern(regexp = "times|interval") String scheduleMode,

        @NotEmpty @Size(max = 24) LocalTime[] scheduleTimes,

        @NotNull @Min(1) @Max(1440) Short intervalMinutes,

        @NotEmpty @Size(max = 3) String[] cropsEnabled,

        @NotNull @DecimalMin("0.70") @DecimalMax("0.98") Float diseaseThreshold,

        @NotNull @DecimalMin("0.40") @DecimalMax("0.85") Float suspectThreshold,

        @NotNull @Min(1) @Max(6) Short minVotes,

        @NotNull @DecimalMin("10") @DecimalMax("100") Float darkMaxBrightness,

        @NotNull Boolean notifySound,
        @NotNull Boolean notifyBrowser,
        @NotNull Boolean notifyEmail,

        @NotNull LocalTime emailTime
) {
}