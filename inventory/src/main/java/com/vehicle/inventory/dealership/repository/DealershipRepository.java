package com.vehicle.inventory.dealership.repository;

import com.vehicle.inventory.dealership.entity.Dealership;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DealershipRepository extends JpaRepository<Dealership, Long> {
}
