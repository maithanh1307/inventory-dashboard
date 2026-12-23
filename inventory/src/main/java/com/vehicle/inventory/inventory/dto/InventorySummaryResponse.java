package com.vehicle.inventory.inventory.dto;

import com.vehicle.inventory.actions.entity.ActionType;

import java.util.Map;

public record InventorySummaryResponse(
        long totalVehicles,
        long agingVehicles,
        double agingPercentage,
        double averageAgeDays,
        long agingWithoutAction,
        Map<ActionType, Long> agingByCurrentAction) {
}
