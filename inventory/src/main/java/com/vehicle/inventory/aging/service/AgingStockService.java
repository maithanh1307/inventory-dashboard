package com.vehicle.inventory.aging.service;

import com.vehicle.inventory.common.api.PageResponse;
import com.vehicle.inventory.inventory.dto.VehicleFilterRequest;
import com.vehicle.inventory.inventory.dto.VehicleResponse;
import com.vehicle.inventory.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AgingStockService {

    private final InventoryService inventoryService;

    public PageResponse<VehicleResponse> listAging(Long dealershipId, String make, String model,
                                                   Integer page, Integer size) {
        VehicleFilterRequest filter = new VehicleFilterRequest(make, model, null, null, true);
        return inventoryService.list(dealershipId, filter, page, size, null); // null sort = oldest first
    }
}
