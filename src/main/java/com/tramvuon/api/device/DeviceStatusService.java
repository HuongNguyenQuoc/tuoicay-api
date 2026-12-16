package com.tramvuon.api.device;

import com.tramvuon.api.sse.SseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks online/offline from {@code <prefix>/status}.
 * The Pico publishes a retained "online" on connect and the broker publishes the retained LWT "offline"
 * when it drops, so after (re)subscribing we always get the current state → keeping it in memory is enough.
 */
@Service
public class DeviceStatusService {

    private static final Logger log = LoggerFactory.getLogger(DeviceStatusService.class);

    private final DeviceRepository deviceRepository;
    private final SseService sseService;
    private final Map<Integer, DeviceStatusResponse> statuses = new ConcurrentHashMap<>();

    public DeviceStatusService(DeviceRepository deviceRepository, SseService sseService) {
        this.deviceRepository = deviceRepository;
        this.sseService = sseService;
    }

    /** Called from the MQTT callback → never throws on bad input. */
    @Transactional(readOnly = true)
    public void handleStatus(String topicPrefix, String payload) {
        String value = payload.trim();
        Boolean online = switch (value) {
            case "online" -> true;
            case "offline" -> false;
            default -> null;
        };
        if (online == null) {
            if (!value.isEmpty()) {
                log.warn("Unknown status from {}: {}", topicPrefix, payload);
            }
            return;
        }

        Device device = deviceRepository.findByTopicPrefix(topicPrefix).orElse(null);
        if (device == null) {
            return;
        }

        DeviceStatusResponse status = new DeviceStatusResponse(device.getId(), online, Instant.now());
        statuses.put(device.getId(), status);
        log.info("Device {} is {}", device.getId(), value);
        sseService.sendToUser(device.getUserId(), "status", status);
    }

    @Transactional(readOnly = true)
    public DeviceStatusResponse get(Integer userId, Integer deviceId) {
        if (deviceRepository.findByIdAndUserId(deviceId, userId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Device not found");
        }
        // online = null → we have not heard from this device since the app started
        return statuses.getOrDefault(deviceId, new DeviceStatusResponse(deviceId, null, null));
    }
}
