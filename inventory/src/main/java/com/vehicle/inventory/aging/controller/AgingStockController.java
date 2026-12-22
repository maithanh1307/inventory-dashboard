package com.vehicle.inventory.aging.controller;

import com.vehicle.inventory.aging.service.AgingStockService;
import com.vehicle.inventory.common.api.ApiPaths;
import com.vehicle.inventory.common.api.PageResponse;
import com.vehicle.inventory.inventory.dto.VehicleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPaths.API_V1 + "/dealerships/{dealerId}/vehicles/aging")
@RequiredArgsConstructor
@Tag(name = "Aging stock")
public class AgingStockController {

    private final AgingStockService agingStockService;

    @GetMapping
    @Operation(summary = "List aging stock (in inventory for more than 90 days), oldest first")
    public PageResponse<VehicleResponse> list(
            @PathVariable Long dealerId,
            @RequestParam(required = false) String make,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return agingStockService.listAging(dealerId, make, model, page, size);
    }
}