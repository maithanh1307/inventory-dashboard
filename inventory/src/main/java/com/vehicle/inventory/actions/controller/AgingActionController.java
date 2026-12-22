package com.vehicle.inventory.actions.controller;

import com.vehicle.inventory.actions.dto.ActionResponse;
import com.vehicle.inventory.actions.dto.LogActionRequest;
import com.vehicle.inventory.actions.service.AgingActionService;
import com.vehicle.inventory.common.api.ApiPaths;
import com.vehicle.inventory.common.security.RequiresRole;
import com.vehicle.inventory.common.security.Role;
import com.vehicle.inventory.common.security.RoleAuthInterceptor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.API_V1 + "/dealerships/{dealerId}/vehicles/{vehicleId}/actions")
@RequiredArgsConstructor
@Tag(name = "Aging actions")
public class AgingActionController {

    private final AgingActionService agingActionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresRole(Role.MANAGER)
    @Operation(summary = "Log a status or proposed action for an aging vehicle (MANAGER only)")
    @Parameters({
            @Parameter(name = RoleAuthInterceptor.USER_HEADER, in = ParameterIn.HEADER, required = true,
                    description = "Name of the manager. Stored as the author of the action."),
            @Parameter(name = RoleAuthInterceptor.ROLE_HEADER, in = ParameterIn.HEADER, required = true,
                    description = "Must be MANAGER")
    })
    public ActionResponse log(@PathVariable Long dealerId,
                              @PathVariable Long vehicleId,
                              @Valid @RequestBody LogActionRequest request,
                              @RequestAttribute(RoleAuthInterceptor.USER_ATTRIBUTE) String loggedBy) {
        return agingActionService.logAction(dealerId, vehicleId, request, loggedBy);
    }

    @GetMapping
    @Operation(summary = "Action history of a vehicle, newest first")
    public List<ActionResponse> history(@PathVariable Long dealerId, @PathVariable Long vehicleId) {
        return agingActionService.getHistory(dealerId, vehicleId);
    }
}
