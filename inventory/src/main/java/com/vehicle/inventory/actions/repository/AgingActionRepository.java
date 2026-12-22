package com.vehicle.inventory.actions.repository;

import com.vehicle.inventory.actions.entity.AgingAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AgingActionRepository
        extends JpaRepository<AgingAction, Long> {

    List<AgingAction> findByVehicleIdOrderByCreatedAtDescIdDesc(
            Long vehicleId
    );

    Optional<AgingAction> findFirstByVehicleIdOrderByCreatedAtDescIdDesc(
            Long vehicleId
    );

    List<AgingAction> findByVehicleIdInOrderByVehicleIdAscCreatedAtDescIdDesc(
            Collection<Long> vehicleIds
    );
}
