package com.tramvuon.api.command;

import com.tramvuon.api.device.Device;
import com.tramvuon.api.device.DeviceRepository;
import com.tramvuon.api.mqtt.MqttPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tramvuon.api.sse.SseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CommandService {

    private static final Logger logger = LoggerFactory.getLogger(CommandService.class);

    private static final Pattern ALLOWED_COMMANDS = Pattern.compile(
            "^(MIST:[1-3]|UNLOCK|TIME:([01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d|AI:[^#\\r\\n]*)$"
    );

    /** Pico's success reply to MIST:n, e.g. "MIST OK 2". */
    private static final Pattern MIST_OK = Pattern.compile("^MIST OK ([1-3])$");

    private final DeviceRepository deviceRepository;
    private final DeviceCommandRepository deviceCommandRepository;
    private final MqttPublisher mqttPublisher;
    private final SseService sseService;

    public CommandService(DeviceRepository deviceRepository,
                          DeviceCommandRepository deviceCommandRepository,
                          MqttPublisher mqttPublisher,
                          SseService sseService) {
        this.deviceRepository = deviceRepository;
        this.deviceCommandRepository = deviceCommandRepository;
        this.mqttPublisher = mqttPublisher;
        this.sseService = sseService;
    }

    @Transactional
    public DeviceCommand send(Integer userId, Integer deviceId, String rawCommand) {
        Device device = findOwnedDevice(userId, deviceId);

        String command = rawCommand == null ? "" : rawCommand.trim();
        if (command.length() > 90 || !ALLOWED_COMMANDS.matcher(command).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid command format");
        }

        DeviceCommand saved = deviceCommandRepository.save(new DeviceCommand(device.getId(), command));
        String topic = device.getTopicPrefix() + "/cmd";
        String payload = command + "#" + saved.getId();
        mqttPublisher.publish(topic, payload);
        return saved;
    }

    /**
     * Command sent by the SYSTEM (e.g. after an analysis), not by a user request.
     * Call it OUTSIDE a transaction: save() commits the row first, so a fast ACK from the Pico can always find it.
     * Never throws: if MQTT is down, the row is removed and false is returned.
     */
    public boolean sendSystemCommand(Device device, Integer analysisId, String command) {
        if (command.length() > 90 || !ALLOWED_COMMANDS.matcher(command).matches()) {
            logger.warn("Refusing invalid system command for device {}: {}", device.getId(), command);
            return false;
        }
        DeviceCommand saved = deviceCommandRepository.save(new DeviceCommand(device.getId(), analysisId, command));
        try {
            mqttPublisher.publish(device.getTopicPrefix() + "/cmd", command + "#" + saved.getId());
            return true;
        } catch (ResponseStatusException e) {
            logger.warn("Could not send {} to device {}: {}", command, device.getId(), e.getReason());
            deviceCommandRepository.delete(saved);
            return false;
        }
    }

    @Transactional(readOnly = true)
    public List<DeviceCommand> listRecent(Integer userId, Integer deviceId) {
        findOwnedDevice(userId, deviceId);
        return deviceCommandRepository.findTop20ByDeviceIdOrderBySentAtDesc(deviceId);
    }

    /**
     * Handles a reply from the Pico on {@code <prefix>/ack}, e.g. {@code "MIST OK 2#15"}.
     * Runs inside the Paho callback → never throws on bad input, only logs and skips.
     */
    @Transactional
    public void handleAck(String topicPrefix, String payload) {
        int hash = payload.lastIndexOf('#');
        if (hash < 0) {
            logger.warn("ACK without command id from {}: {}", topicPrefix, payload);
            return;
        }

        Integer commandId;
        try {
            commandId = Integer.valueOf(payload.substring(hash + 1).trim());
        } catch (NumberFormatException _) {
            logger.warn("ACK with invalid command id from {}: {}", topicPrefix, payload);
            return;
        }
        String ackText = payload.substring(0, hash).trim();

        Device device = deviceRepository.findByTopicPrefix(topicPrefix).orElse(null);
        if (device == null) {
            return;
        }

        DeviceCommand command = deviceCommandRepository.findByIdAndDeviceId(commandId, device.getId()).orElse(null);
        if (command == null) {
            logger.warn("ACK for unknown command {} from {}", commandId, topicPrefix);
            return;
        }

        command.acknowledge(ackText);

        Matcher mistOk = MIST_OK.matcher(ackText);
        if (mistOk.matches()) {
            device.setMistMode(Short.parseShort(mistOk.group(1)));
        }

        sseService.sendToUser(device.getUserId(), "command_ack", CommandResponse.from(command));
    }

    private Device findOwnedDevice(Integer userId, Integer deviceId) {
        return deviceRepository.findByIdAndUserId(deviceId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Device not found"));
    }
}
