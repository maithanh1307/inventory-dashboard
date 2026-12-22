package com.vehicle.inventory.actions.mapper;

import com.vehicle.inventory.actions.dto.ActionResponse;
import com.vehicle.inventory.actions.dto.CurrentActionSummary;
import com.vehicle.inventory.actions.entity.AgingAction;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

public final class AgingActionMapper {
    private AgingActionMapper() {
    }

    public static ActionResponse toResponse(AgingAction action) {
        return new ActionResponse(
                action.getId(),
                action.getVehicleId(),
                action.getActionType(),
                action.getNote(),
                action.getLoggedBy(),
                toInstant(action.getCreatedAt()));
    }

    public static CurrentActionSummary toSummary(AgingAction action) {
        if (action == null) {
            return null;
        }
        return new CurrentActionSummary(
                action.getActionType(),
                action.getNote(),
                action.getLoggedBy(),
                toInstant(action.getCreatedAt()));
    }

    // Stored as UTC without a zone; the API returns an unambiguous instant ("...Z").
    private static Instant toInstant(LocalDateTime utcDateTime) {
        return utcDateTime.toInstant(ZoneOffset.UTC);
    }
}
