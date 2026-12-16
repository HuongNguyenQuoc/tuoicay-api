package com.tramvuon.api.device;

import java.time.Instant;

/** online: true / false, or null when unknown (no status message received yet). */
public record DeviceStatusResponse(
        Integer deviceId,
        Boolean online,
        Instant changedAt
) {
}
