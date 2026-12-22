package com.vehicle.inventory.actions.dto;

import com.vehicle.inventory.actions.entity.ActionType;

import java.time.Instant;

public record CurrentActionSummary(ActionType actionType, String note, String loggedBy, Instant loggedAt) {
}
