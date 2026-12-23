package com.vehicle.inventory.inventory.service;
import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.repository.AgingActionRepository;
import com.vehicle.inventory.aging.service.AgingPolicy;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.service.DealershipService;
import com.vehicle.inventory.inventory.dto.InventorySummaryResponse;
import com.vehicle.inventory.inventory.dto.VehicleFilterRequest;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.repository.VehicleRepository;
import com.vehicle.inventory.inventory.repository.VehicleSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InventorySummaryService {

    private final DealershipService dealershipService;
    private final VehicleRepository vehicleRepository;
    private final AgingActionRepository actionRepository;
    private final AgingPolicy agingPolicy;

    @Transactional(readOnly = true)
    public InventorySummaryResponse summarize(Long dealershipId) {
        Dealership dealership = dealershipService.getById(dealershipId);
        LocalDate today = agingPolicy.today(dealership.zoneId());
        LocalDate cutoff = agingPolicy.agingCutoff(today);

        // The same specification as the list endpoint, so the numbers always match the list.
        long total = vehicleRepository.count(VehicleSpecifications.forFilter(
                dealershipId, new VehicleFilterRequest(null, null, null, null, null), today, cutoff));
        long aging = vehicleRepository.count(VehicleSpecifications.forFilter(
                dealershipId, new VehicleFilterRequest(null, null, null, null, true), today, cutoff));

        List<String> statusNames = VehicleStatus.INVENTORY.stream().map(Enum::name).toList();
        Double averageAge = vehicleRepository.averageAgeInDays(dealershipId, statusNames, today);

        Map<ActionType, Long> byAction = new EnumMap<>(ActionType.class);
        for (ActionType type : ActionType.values()) {
            byAction.put(type, 0L);
        }
        actionRepository.countAgingVehiclesByCurrentAction(dealershipId, VehicleStatus.INVENTORY, cutoff)
                .forEach(row -> byAction.put(row.getActionType(), row.getVehicleCount()));

        long withAction = byAction.values().stream().mapToLong(Long::longValue).sum();

        return new InventorySummaryResponse(
                total,
                aging,
                total == 0 ? 0.0 : round1(aging * 100.0 / total),
                averageAge == null ? 0.0 : round1(averageAge),
                Math.max(0, aging - withAction),
                byAction);
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}