package com.tramvuon.api.settings;

import java.time.LocalTime;

public record SettingsResponse(
        boolean autoEnabled,
        String scheduleMode,
        LocalTime[] scheduleTimes,
        short intervalMinutes,
        String[] cropsEnabled,
        float diseaseThreshold,
        float suspectThreshold,
        short minVotes,
        float darkMaxBrightness,
        boolean notifySound,
        boolean notifyBrowser,
        boolean notifyEmail,
        LocalTime emailTime
) {
    public static SettingsResponse from(UserSettings s) {
        return new SettingsResponse(
                s.isAutoEnabled(),
                s.getScheduleMode(),
                s.getScheduleTimes(),
                s.getIntervalMinutes(),
                s.getCropsEnabled(),
                s.getDiseaseThreshold(),
                s.getSuspectThreshold(),
                s.getMinVotes(),
                s.getDarkMaxBrightness(),
                s.isNotifySound(),
                s.isNotifyBrowser(),
                s.isNotifyEmail(),
                s.getEmailTime()
        );
    }
}
