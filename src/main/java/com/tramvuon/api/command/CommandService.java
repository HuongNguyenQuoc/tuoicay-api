package com.tramvuon.api.command;

import com.tramvuon.api.device.Device;
import com.tramvuon.api.device.DeviceRepository;
import com.tramvuon.api.mqtt.MqttPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class CommandService {

    private static final Pattern ALLOWED_COMMANDS = Pattern.compile(
            "^(MIST:[1-3]|UNLOCK|TIME:([01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d|AI:[^#\\r\\n]+\\|[^#\\r\\n]+)$"
    );

    private final DeviceRepository deviceRepository;
    private final DeviceCommandRepository deviceCommandRepository;
    private final MqttPublisher mqttPublisher;

    public CommandService(DeviceRepository deviceRepository,
                          DeviceCommandRepository deviceCommandRepository,
                          MqttPublisher mqttPublisher) {
        this.deviceRepository = deviceRepository;
        this.deviceCommandRepository = deviceCommandRepository;
        this.mqttPublisher = mqttPublisher;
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

    @Transactional(readOnly = true)
    public List<DeviceCommand> listRecent(Integer userId, Integer deviceId) {
        findOwnedDevice(userId, deviceId);
        return deviceCommandRepository.findTop20ByDeviceIdOrderBySentAtDesc(deviceId);
    }

    private Device findOwnedDevice(Integer userId, Integer deviceId) {
        return deviceRepository.findByIdAndUserId(deviceId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Device not found"));
    }
}
