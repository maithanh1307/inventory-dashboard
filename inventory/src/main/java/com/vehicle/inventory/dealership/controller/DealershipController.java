package com.vehicle.inventory.dealership.controller;

import com.vehicle.inventory.common.api.ApiPaths;
import com.vehicle.inventory.dealership.dto.DealershipResponse;
import com.vehicle.inventory.dealership.service.DealershipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.API_V1 + "/dealerships")
@RequiredArgsConstructor
@Tag(name = "Dealerships")
public class DealershipController {

    private final DealershipService dealershipService;

    @GetMapping
    @Operation(summary = "List dealerships (to pick the dealership for the other endpoints)")
    public List<DealershipResponse> list() {
        return dealershipService.findAll();
    }
}
