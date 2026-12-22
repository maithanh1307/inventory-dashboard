package com.vehicle.inventory.inventory.mapper;

import com.vehicle.inventory.actions.dto.CurrentActionSummary;
import com.vehicle.inventory.aging.dto.AgingInfo;
import com.vehicle.inventory.inventory.dto.VehicleResponse;
import com.vehicle.inventory.inventory.entity.Vehicle;


public final class VehicleMapper {

    private VehicleMapper() {
    }

    public static VehicleResponse toResponse(Vehicle vehicle, AgingInfo agingInfo, CurrentActionSummary currentAction) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getVin(),
                vehicle.getMake(),
                vehicle.getModel(),
                vehicle.getModelYear(),
                vehicle.getTrimLevel(),
                vehicle.getColour(),
                vehicle.getPrice(),
                vehicle.getCurrency(),
                vehicle.getStockInDate(),
                vehicle.getStatus(),
                agingInfo.ageInDays(),
                agingInfo.aging(),
                currentAction);
    }
}
