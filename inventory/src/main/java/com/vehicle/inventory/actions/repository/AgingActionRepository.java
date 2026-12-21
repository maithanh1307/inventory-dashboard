package com.vehicle.inventory.actions.repository;

import com.vehicle.inventory.actions.entity.AgingAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AgingActionRepository extends JpaRepository<AgingAction, Long> {
    List<AgingAction> findByVehicleIdOrderByCreatedAtDescIdDesc(Long vehicleId);

    Optional<AgingAction> findFirstByVehicleIdOrderByCreatedAtDescIdDesc(Long vehicleId);
}
