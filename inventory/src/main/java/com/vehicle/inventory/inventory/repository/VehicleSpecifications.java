package com.vehicle.inventory.inventory.repository;

import com.vehicle.inventory.inventory.dto.VehicleFilterRequest;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;

import org.flywaydb.core.internal.util.StringUtils;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public final class VehicleSpecifications {

    private VehicleSpecifications() {
    }

    public static Specification<Vehicle> forFilter(Long dealershipId, VehicleFilterRequest filter,
                                                   LocalDate today, LocalDate agingCutoff) {
        Specification<Vehicle> spec = inDealership(dealershipId).and(isInventory());

        if (filter.make() != null) {
            spec = spec.and(makeEquals(filter.make()));
        }
        if (filter.model() != null) {
            spec = spec.and(modelEquals(filter.model()));
        }
        if (filter.minAgeDays() != null) {
            // at least N days old  <=>  stocked in on or before (today - N)
            spec = spec.and(stockedOnOrBefore(today.minusDays(filter.minAgeDays())));
        }
        if (filter.maxAgeDays() != null) {
            // at most N days old  <=>  stocked in on or after (today - N)
            spec = spec.and(stockedOnOrAfter(today.minusDays(filter.maxAgeDays())));
        }
        if (filter.aging() != null) {
            spec = spec.and(filter.aging()
                    ? stockedBefore(agingCutoff)
                    : stockedOnOrAfter(agingCutoff));
        }
        return spec;
    }

    static Specification<Vehicle> inDealership(Long dealershipId) {
        return (root, query, cb) -> cb.equal(root.get("dealershipId"), dealershipId);
    }

    static Specification<Vehicle> isInventory() {
        return (root, query, cb) -> root.get("status").in(VehicleStatus.IN_STOCK);
    }

    static Specification<Vehicle> makeEquals(String make) {
        return (root, query, cb) -> cb.equal(root.get("make"), make);
    }

    static Specification<Vehicle> modelEquals(String model) {
        return (root, query, cb) -> cb.equal(root.get("model"), model);
    }

    static Specification<Vehicle> stockedBefore(LocalDate date) {
        return (root, query, cb) -> cb.lessThan(root.<LocalDate>get("stockInDate"), date);
    }

    static Specification<Vehicle> stockedOnOrBefore(LocalDate date) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.<LocalDate>get("stockInDate"), date);
    }

    static Specification<Vehicle> stockedOnOrAfter(LocalDate date) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.<LocalDate>get("stockInDate"), date);
    }
}

