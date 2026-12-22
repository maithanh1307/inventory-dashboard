package com.vehicle.inventory.inventory.repository;

import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    Optional<Vehicle> findByIdAndDealershipId(Long id, Long dealershipId);

    Page<Vehicle> findByDealershipIdAndStatusIn(Long dealershipId,
                                                Collection<VehicleStatus> statuses,
                                                Pageable pageable);

    boolean existsByVin(String vin);

    Page<Vehicle> findByDealershipIdAndStatus(Long dealershipId, VehicleStatus status, Pageable pageable);

    Page<Vehicle> findAll(Specification<Vehicle> spec, Pageable pageable);
}
