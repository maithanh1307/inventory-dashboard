package com.vehicle.inventory.actions.service;



import com.vehicle.inventory.actions.dto.ActionResponse;
import com.vehicle.inventory.actions.dto.CurrentActionSummary;
import com.vehicle.inventory.actions.dto.LogActionRequest;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.actions.mapper.AgingActionMapper;
import com.vehicle.inventory.actions.repository.AgingActionRepository;
import com.vehicle.inventory.aging.dto.AgingInfo;
import com.vehicle.inventory.aging.service.AgingPolicy;
import com.vehicle.inventory.common.exception.BusinessRuleViolationException;
import com.vehicle.inventory.common.exception.ConflictException;
import com.vehicle.inventory.common.exception.ResourceNotFoundException;
import com.vehicle.inventory.common.metrics.InventoryMetrics;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.service.DealershipService;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.repository.VehicleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgingActionService {

    private final DealershipService dealershipService;
    private final VehicleRepository vehicleRepository;
    private final AgingActionRepository actionRepository;
    private final AgingPolicy agingPolicy;
    private final InventoryMetrics metrics;

    /**
     * Logs a status/action for an aging vehicle. One transaction: the rules are checked
     * and the row is inserted together, so a failure leaves nothing behind (EC-25).
     * loggedBy is the authenticated manager's name (from the role check, not from the body).
     */
    @Transactional
    public ActionResponse logAction(Long dealershipId, Long vehicleId, LogActionRequest request, String loggedBy) {
        Dealership dealership = dealershipService.getById(dealershipId);

        // OPTIMISTIC lock (T-25): if the vehicle is changed (e.g. sold) by another request before
        // we commit, the commit fails and the caller gets a 409 instead of a decision based on stale data.
        Vehicle vehicle = vehicleRepository.findForActionByIdAndDealershipId(vehicleId, dealershipId)
                .orElseThrow(() -> notFound(vehicleId));

        if (vehicle.getStatus() == VehicleStatus.SOLD) {
            throw new ConflictException("Vehicle " + vehicleId + " has been sold");
        }

        AgingInfo aging = agingPolicy.evaluate(vehicle.getStockInDate(), dealership.zoneId());
        if (!aging.aging()) {
            throw new BusinessRuleViolationException("Vehicle " + vehicleId + " is not aging stock (age "
                    + aging.ageInDays() + " days)");
        }

        AgingAction saved = actionRepository.save(new AgingAction(
                vehicle.getId(),
                request.actionType(),
                cleanNote(request.note()),
                loggedBy));

        metrics.actionLogged(saved.getActionType());   // counted after the commit succeeds

        // IDs and the type only: free-text notes stay out of the logs.
        log.info("Action {} logged for vehicle {} (dealership {})", saved.getActionType(), vehicleId, dealershipId);
        return AgingActionMapper.toResponse(saved);
    }


    @Transactional(readOnly = true)
    public List<ActionResponse> getHistory(Long dealershipId, Long vehicleId) {
        dealershipService.getById(dealershipId);
        requireVehicle(dealershipId, vehicleId);

        return findHistory(vehicleId).stream().map(AgingActionMapper::toResponse).toList();
    }


    @Transactional(readOnly = true)
    public List<AgingAction> findHistory(Long vehicleId) {
        return actionRepository.findByVehicleIdOrderByCreatedAtDescIdDesc(vehicleId);
    }

    @Transactional(readOnly = true)
    public Map<Long, CurrentActionSummary> findCurrentActions(Collection<Long> vehicleIds) {
        if (vehicleIds.isEmpty()) {
            return Map.of(); // avoid an invalid "IN ()" query for an empty page
        }
        Map<Long, CurrentActionSummary> current = new HashMap<>();
        for (AgingAction action : actionRepository.findByVehicleIdInOrderByVehicleIdAscCreatedAtDescIdDesc(vehicleIds)) {
            current.putIfAbsent(action.getVehicleId(), AgingActionMapper.toSummary(action));
        }
        return current;
    }

    // A vehicle of another dealership looks exactly like a missing one (EC-20).
    private Vehicle requireVehicle(Long dealershipId, Long vehicleId) {
        return vehicleRepository.findByIdAndDealershipId(vehicleId, dealershipId)
                .orElseThrow(() -> notFound(vehicleId));
    }

    private ResourceNotFoundException notFound(Long vehicleId) {
        return new ResourceNotFoundException("Vehicle " + vehicleId + " not found");
    }

    private String cleanNote(String note) {
        return note == null || note.isBlank() ? null : note.trim();
    }
}

