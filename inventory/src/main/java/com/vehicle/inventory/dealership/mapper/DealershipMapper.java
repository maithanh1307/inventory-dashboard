package com.vehicle.inventory.dealership.mapper;

import com.vehicle.inventory.dealership.dto.DealershipResponse;
import com.vehicle.inventory.dealership.entity.Dealership;

public final class DealershipMapper {

    private DealershipMapper() {
    }

    public static DealershipResponse toResponse(Dealership dealership) {
        return new DealershipResponse(dealership.getId(), dealership.getName(), dealership.getTimezone());
    }
}
