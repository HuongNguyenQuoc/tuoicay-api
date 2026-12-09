package com.tramvuon.api.device;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DeviceService {

    private final DeviceRepository deviceRepository;

    public DeviceService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    @Transactional(readOnly = true)
    public List<DeviceResponse> list(Integer userId) {
        return deviceRepository.findByUserIdOrderByIdAsc(userId)
                .stream()
                .map(DeviceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DeviceResponse get(Integer userId, Integer deviceId) {
        return DeviceResponse.from(findOwned(userId, deviceId));
    }

    private Device findOwned(Integer userId, Integer deviceId) {
        return deviceRepository.findByIdAndUserId(deviceId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Device not found"));
    }


    @Transactional
    public DeviceResponse create(Integer userId, DeviceRequest request) {
        if (deviceRepository.existsByTopicPrefix(request.topicPrefix())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Topic prefix already exists");
        }
        Device device = new Device(
                userId,
                request.name().trim(),
                request.mqttHost().trim(),
                request.mqttPort(),
                request.topicPrefix()
        );
        return DeviceResponse.from(deviceRepository.save(device));
    }

    @Transactional
    public DeviceResponse update(Integer userId, Integer deviceId, DeviceRequest request) {
        Device device = findOwned(userId, deviceId);

        boolean prefixChanged = !device.getTopicPrefix().equals(request.topicPrefix());
        if (prefixChanged && deviceRepository.existsByTopicPrefix(request.topicPrefix())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Topic prefix already exists");
        }

        device.setName(request.name().trim());
        device.setMqttHost(request.mqttHost().trim());
        device.setMqttPort(request.mqttPort());
        device.setTopicPrefix(request.topicPrefix());
        return DeviceResponse.from(device);
    }

    @Transactional
    public void delete(Integer userId, Integer deviceId) {
        Device device = findOwned(userId, deviceId);
        try {
            deviceRepository.delete(device);
            deviceRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Device has sensor data or commands and cannot be deleted");
        }
    }

}
