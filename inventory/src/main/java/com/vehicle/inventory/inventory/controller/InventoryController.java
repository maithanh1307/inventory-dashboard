package com.vehicle.inventory.inventory.controller;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.common.api.ApiPaths;
import com.vehicle.inventory.common.api.PageResponse;
import com.vehicle.inventory.inventory.dto.*;
import com.vehicle.inventory.inventory.service.InventoryService;
import com.vehicle.inventory.inventory.service.InventorySummaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiPaths.API_V1 + "/dealerships/{dealerId}")
@RequiredArgsConstructor
@Tag(name = "Inventory")
public class InventoryController {

    private final InventoryService inventoryService;
    private final InventorySummaryService inventorySummaryService;

    @GetMapping("/vehicles")
    @Operation(summary = "List a dealership's vehicles (filterable, sortable, paginated)")
    public PageResponse<VehicleResponse> list(
            @PathVariable Long dealerId,
            @Parameter(description = "Exact make, case-insensitive") @RequestParam(required = false) String make,
            @Parameter(description = "Exact model, case-insensitive") @RequestParam(required = false) String model,
            @Parameter(description = "Minimum age in days") @RequestParam(required = false) Integer minAgeDays,
            @Parameter(description = "Maximum age in days") @RequestParam(required = false) Integer maxAgeDays,
            @Parameter(description = "true = only aging stock, false = only non-aging") @RequestParam(required = false) Boolean aging,
            @Parameter(description = "The vehicle's CURRENT action is of this type") @RequestParam(required = false) ActionType actionType,
            @Parameter(description = "true = at least one action logged, false = no action yet") @RequestParam(required = false) Boolean hasAction,
            @Parameter(description = "Page number, starting at 0") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, default 20, maximum 100") @RequestParam(required = false) Integer size,
            @Parameter(description = "field,direction. Fields: age, stockInDate, price, make, model, modelYear. Default: age,desc")
            @RequestParam(required = false) String sort) {

        VehicleFilterRequest filter = new VehicleFilterRequest(
                make, model, minAgeDays, maxAgeDays, aging, actionType, hasAction);
        return inventoryService.list(dealerId, filter, page, size, sort);
    }

    @GetMapping("/vehicles/{vehicleId}")
    @Operation(summary = "One vehicle with its age, current action and full action history")
    public VehicleDetailResponse detail(@PathVariable Long dealerId, @PathVariable Long vehicleId) {
        return inventoryService.getDetail(dealerId, vehicleId);
    }

    @GetMapping("/inventory/summary")
    @Operation(summary = "Dashboard numbers: totals, aging count and share, average age, aging by action status")
    public InventorySummaryResponse summary(@PathVariable Long dealerId) {
        return inventorySummaryService.summarize(dealerId);
    }

    @GetMapping("/inventory/filters")
    @Operation(summary = "Makes and models in this dealership's inventory, for the filter dropdowns")
    public FilterOptionsResponse filterOptions(@PathVariable Long dealerId) {
        return inventoryService.getFilterOptions(dealerId);
    }
}

