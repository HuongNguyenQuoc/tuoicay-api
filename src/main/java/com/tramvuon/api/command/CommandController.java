package com.tramvuon.api.command;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/devices/{deviceId}/commands")
public class CommandController {

    private final CommandService commandService;

    public CommandController(CommandService commandService) {
        this.commandService = commandService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommandResponse send(@AuthenticationPrincipal Integer userId,
                                @PathVariable Integer deviceId,
                                @Valid @RequestBody CommandRequest request) {
        return CommandResponse.from(commandService.send(userId, deviceId, request.command()));
    }

    @GetMapping
    public List<CommandResponse> listRecent(@AuthenticationPrincipal Integer userId,
                                            @PathVariable Integer deviceId) {
        return commandService.listRecent(userId, deviceId)
                .stream()
                .map(CommandResponse::from)
                .toList();
    }
}
