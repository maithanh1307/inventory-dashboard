package com.vehicle.inventory.actions.dto;

import com.vehicle.inventory.actions.entity.ActionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;


public record LogActionRequest(@NotNull(message = "actionType is required")
                               ActionType actionType,

                               @Size(max = 500, message = "note must be at most 500 characters")
                               String note,

                               @NotBlank(message = "loggedBy is required")
                               @Size(max = 100, message = "loggedBy must be at most 100 characters")
                               String loggedBy) {
}
