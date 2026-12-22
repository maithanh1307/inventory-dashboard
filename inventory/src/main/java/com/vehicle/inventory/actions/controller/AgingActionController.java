package com.vehicle.inventory.actions.controller;

import com.vehicle.inventory.actions.dto.ActionResponse;
import com.vehicle.inventory.actions.dto.LogActionRequest;
import com.vehicle.inventory.actions.service.AgingActionService;
import com.vehicle.inventory.common.api.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.API_V1 + "/dealerships/{dealerId}/vehicles/{vehicleId}/actions")
@RequiredArgsConstructor
@Tag(name = "Aging actions")
public class AgingActionController {

    private final AgingActionService agingActionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Log a status or proposed action for an aging vehicle")
    public ActionResponse log(@PathVariable Long dealerId,
                              @PathVariable Long vehicleId,
                              @Valid @RequestBody LogActionRequest request) {
        return agingActionService.logAction(dealerId, vehicleId, request);
    }

    @GetMapping
    @Operation(summary = "Action history of a vehicle, newest first")
    public List<ActionResponse> history(@PathVariable Long dealerId, @PathVariable Long vehicleId) {
        return agingActionService.getHistory(dealerId, vehicleId);
    }
}
