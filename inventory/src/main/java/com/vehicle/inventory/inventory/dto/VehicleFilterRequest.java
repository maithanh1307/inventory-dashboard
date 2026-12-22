package com.vehicle.inventory.inventory.dto;

import com.vehicle.inventory.common.exception.InvalidFilterException;
import jakarta.validation.constraints.Min;

public record VehicleFilterRequest(
        String make,
        String model,
        Integer minAgeDays,
        Integer maxAgeDays,
        Boolean aging) {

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
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
