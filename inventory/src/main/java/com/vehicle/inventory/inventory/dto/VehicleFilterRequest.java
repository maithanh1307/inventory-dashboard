package com.vehicle.inventory.inventory.dto;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.common.exception.InvalidFilterException;
import jakarta.validation.constraints.Min;

public record VehicleFilterRequest(
        String make,
        String model,
        Integer minAgeDays,
        Integer maxAgeDays,
        Boolean aging,
        ActionType actionType,
        Boolean hasAction) {

    public VehicleFilterRequest {
        make = blankToNull(make);
        model = blankToNull(model);

        if (minAgeDays != null && minAgeDays < 0) {
            throw new InvalidFilterException("minAgeDays must be 0 or greater");
        }
        if (maxAgeDays != null && maxAgeDays < 0) {
            throw new InvalidFilterException("maxAgeDays must be 0 or greater");
        }
        if (minAgeDays != null && maxAgeDays != null && minAgeDays > maxAgeDays) {
            throw new InvalidFilterException("minAgeDays must not exceed maxAgeDays");
        }
        if (actionType != null && Boolean.FALSE.equals(hasAction)) {
            throw new InvalidFilterException("actionType cannot be combined with hasAction=false");
        }
    }

    /** The Stage 4 form (no action filters), so existing callers keep working. */
    public VehicleFilterRequest(String make, String model, Integer minAgeDays, Integer maxAgeDays, Boolean aging) {
        this(make, model, minAgeDays, maxAgeDays, aging, null, null);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
