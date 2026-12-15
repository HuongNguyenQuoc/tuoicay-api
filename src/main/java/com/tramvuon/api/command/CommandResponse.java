package com.tramvuon.api.command;

import java.time.Instant;

public record CommandResponse(
        Integer id,
        Integer deviceId,
        Integer analysisId,
        String command,
        Instant sentAt,
        String ackText,
        Instant ackAt
) {
    public static CommandResponse from(DeviceCommand cmd) {
        return new CommandResponse(
                cmd.getId(),
                cmd.getDeviceId(),
                cmd.getAnalysisId(),
                cmd.getCommand(),
                cmd.getSentAt(),
                cmd.getAckText(),
                cmd.getAckAt()
        );
    }
}
