package com.vehicle.inventory.actions.repository;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.entity.AgingAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AgingActionRepository extends JpaRepository<AgingAction, Long> {

    // Both single-vehicle methods match idx_aging_action_vehicle_created (vehicle_id, created_at DESC, id DESC).
    List<AgingAction> findByVehicleIdOrderByCreatedAtDescIdDesc(Long vehicleId);

    Optional<AgingAction> findFirstByVehicleIdOrderByCreatedAtDescIdDesc(Long vehicleId);

    // One query for a whole page of vehicles (T-18): rows grouped by vehicle, newest first.
    List<AgingAction> findByVehicleIdInOrderByVehicleIdAscCreatedAtDescIdDesc(Collection<Long> vehicleIds);

    @Query("""
            select a.actionType as actionType, count(a) as vehicleCount
            from AgingAction a
            where a.id = (select max(a2.id) from AgingAction a2 where a2.vehicleId = a.vehicleId)
              and a.vehicleId in (select v.id from Vehicle v
                                  where v.dealershipId = :dealershipId
                                    and v.status in :statuses
                                    and v.stockInDate < :cutoff)
            group by a.actionType
            """)
    List<ActionCountView> countAgingVehiclesByCurrentAction(
            @Param("dealershipId") Long dealershipId,
            @Param("statuses") Collection<com.vehicle.inventory.inventory.entity.VehicleStatus> statuses,
            @Param("cutoff") LocalDate cutoff);

    interface ActionCountView {
        ActionType getActionType();

        Long getVehicleCount();
    }
}
