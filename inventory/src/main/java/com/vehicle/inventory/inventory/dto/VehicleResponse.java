package com.vehicle.inventory.inventory.dto;

import com.vehicle.inventory.actions.dto.CurrentActionSummary;
import com.vehicle.inventory.inventory.entity.VehicleStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VehicleResponse(
        Long id,
        String vin,
        String make,
        String model,
        int modelYear,
        String trimLevel,
        String colour,
        BigDecimal price,
        String currency,
        LocalDate stockInDate,
        VehicleStatus status,
        int ageInDays,
        boolean aging,
        CurrentActionSummary currentAction) {
}
