package com.vehicle.inventory.inventory.service;

import com.vehicle.inventory.actions.dto.CurrentActionSummary;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.actions.mapper.AgingActionMapper;
import com.vehicle.inventory.actions.repository.AgingActionRepository;
import com.vehicle.inventory.actions.service.AgingActionService;
import com.vehicle.inventory.aging.service.AgingPolicy;
import com.vehicle.inventory.common.api.PageRequestFactory;
import com.vehicle.inventory.common.api.PageResponse;
import com.vehicle.inventory.common.config.PaginationProperties;
import com.vehicle.inventory.common.exception.InvalidFilterException;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.service.DealershipService;
import com.vehicle.inventory.inventory.dto.VehicleFilterRequest;
import com.vehicle.inventory.inventory.dto.VehicleResponse;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.mapper.VehicleMapper;
import com.vehicle.inventory.inventory.repository.VehicleRepository;
import com.vehicle.inventory.inventory.repository.VehicleSpecifications;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final DealershipService dealershipService;
    private final VehicleRepository vehicleRepository;
    private final AgingPolicy agingPolicy;
    private final AgingActionService agingActionService;
    private final PageRequestFactory pageRequestFactory;

    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> list(Long dealershipId, VehicleFilterRequest filter,
                                              Integer page, Integer size, String sort) {
        Dealership dealership = dealershipService.getById(dealershipId);      // 404 if unknown
        LocalDate today = agingPolicy.today(dealership.zoneId());

        Pageable pageable = pageRequestFactory.create(page, size, VehicleSorting.parse(sort));
        Specification<Vehicle> spec = VehicleSpecifications.forFilter(
                dealershipId, filter, today, agingPolicy.agingCutoff(today));

        Page<Vehicle> vehicles = vehicleRepository.findAll(spec, pageable);   // 1 query (+1 count when needed)

        // T-18: the latest action of every vehicle on this page, fetched with ONE query (no N+1).
        List<Long> vehicleIds = vehicles.getContent().stream().map(Vehicle::getId).toList();
        Map<Long, CurrentActionSummary> currentActions = agingActionService.findCurrentActions(vehicleIds);

        return PageResponse.from(vehicles.map(vehicle -> VehicleMapper.toResponse(
                vehicle,
                agingPolicy.evaluate(vehicle.getStockInDate(), today),
                currentActions.get(vehicle.getId()))));
    }
}
