package com.vehicle.inventory.inventory.dto;

import com.vehicle.inventory.actions.dto.ActionResponse;

import java.util.List;

public record VehicleDetailResponse(VehicleResponse vehicle, List<ActionResponse> actionHistory) {
}
