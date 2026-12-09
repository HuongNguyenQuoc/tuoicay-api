package com.tramvuon.api.device;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @GetMapping
    public List<DeviceResponse> list(@AuthenticationPrincipal Integer userId) {
        return deviceService.list(userId);
    }

    @GetMapping("/{id}")
    public DeviceResponse get(@AuthenticationPrincipal Integer userId, @PathVariable Integer id) {
        return deviceService.get(userId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceResponse create(@AuthenticationPrincipal Integer userId,
                                 @Valid @RequestBody DeviceRequest request) {
        return deviceService.create(userId, request);
    }

    @PutMapping("/{id}")
    public DeviceResponse update(@AuthenticationPrincipal Integer userId,
                                 @PathVariable Integer id,
                                 @Valid @RequestBody DeviceRequest request) {
        return deviceService.update(userId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Integer userId, @PathVariable Integer id) {
        deviceService.delete(userId, id);
    }
}
