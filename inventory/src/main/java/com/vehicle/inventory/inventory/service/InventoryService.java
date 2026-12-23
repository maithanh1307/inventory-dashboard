package com.vehicle.inventory.inventory.service;

import com.vehicle.inventory.actions.dto.CurrentActionSummary;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.actions.mapper.AgingActionMapper;
import com.vehicle.inventory.actions.repository.AgingActionRepository;
import com.vehicle.inventory.actions.service.AgingActionService;
import com.vehicle.inventory.aging.dto.AgingInfo;
import com.vehicle.inventory.aging.service.AgingPolicy;
import com.vehicle.inventory.common.api.PageRequestFactory;
import com.vehicle.inventory.common.api.PageResponse;
import com.vehicle.inventory.common.config.PaginationProperties;
import com.vehicle.inventory.common.exception.InvalidFilterException;
import com.vehicle.inventory.common.exception.ResourceNotFoundException;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.service.DealershipService;
import com.vehicle.inventory.inventory.dto.FilterOptionsResponse;
import com.vehicle.inventory.inventory.dto.VehicleDetailResponse;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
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

        // The latest action of every vehicle on this page, fetched with ONE query (no N+1).
        List<Long> vehicleIds = vehicles.getContent().stream().map(Vehicle::getId).toList();
        Map<Long, CurrentActionSummary> currentActions = agingActionService.findCurrentActions(vehicleIds);

        return PageResponse.from(vehicles.map(vehicle -> VehicleMapper.toResponse(
                vehicle,
                agingPolicy.evaluate(vehicle.getStockInDate(), today),
                currentActions.get(vehicle.getId()))));
    }

    /** One vehicle with its full action history. Any status can be viewed, including SOLD. */
    @Transactional(readOnly = true)
    public VehicleDetailResponse getDetail(Long dealershipId, Long vehicleId) {
        Dealership dealership = dealershipService.getById(dealershipId);
        Vehicle vehicle = vehicleRepository.findByIdAndDealershipId(vehicleId, dealershipId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle " + vehicleId + " not found"));

        List<AgingAction> history = agingActionService.findHistory(vehicleId);   // newest first
        AgingInfo aging = agingPolicy.evaluate(vehicle.getStockInDate(), dealership.zoneId());
        CurrentActionSummary current = AgingActionMapper.toSummary(history.isEmpty() ? null : history.get(0));

        return new VehicleDetailResponse(
                VehicleMapper.toResponse(vehicle, aging, current),
                history.stream().map(AgingActionMapper::toResponse).toList());
    }

    /** Makes and models that exist in this dealership's inventory, for the filter dropdowns. */
    @Transactional(readOnly = true)
    public FilterOptionsResponse getFilterOptions(Long dealershipId) {
        dealershipService.getById(dealershipId);

        Map<String, List<String>> modelsByMake = new LinkedHashMap<>();   // keeps the sorted order
        vehicleRepository.findDistinctMakeModels(dealershipId, VehicleStatus.INVENTORY)
                .forEach(row -> modelsByMake.computeIfAbsent(row.getMake(), make -> new ArrayList<>())
                        .add(row.getModel()));

        return new FilterOptionsResponse(new ArrayList<>(modelsByMake.keySet()), modelsByMake);
    }
}
