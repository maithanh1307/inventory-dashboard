package com.vehicle.inventory.actions.dto;

import com.vehicle.inventory.actions.entity.ActionType;

import java.time.Instant;

public record ActionResponse(Long id,
                             Long vehicleId,
                             ActionType actionType,
                             String note,
                             String loggedBy,
                             Instant createdAt) {
}
