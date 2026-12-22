package com.vehicle.inventory.inventory.repository;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.inventory.dto.VehicleFilterRequest;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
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
        if (filter.hasAction() != null) {
            spec = spec.and(filter.hasAction() ? hasAnyAction() : hasNoAction());
        }
        if (filter.actionType() != null) {
            spec = spec.and(currentActionIs(filter.actionType()));
        }
        return spec;
    }

    static Specification<Vehicle> inDealership(Long dealershipId) {
        return (root, query, cb) -> cb.equal(root.get("dealershipId"), dealershipId);
    }

    static Specification<Vehicle> isInventory() {
        return (root, query, cb) -> root.get("status").in(VehicleStatus.INVENTORY);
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

    // ---- action filters (T-22): subqueries on the action log ----

    /** EXISTS (select 1 from aging_action where vehicle_id = vehicle.id) */
    static Specification<Vehicle> hasAnyAction() {
        return (root, query, cb) -> cb.exists(actionsOf(root, query, cb));
    }

    static Specification<Vehicle> hasNoAction() {
        return (root, query, cb) -> cb.not(cb.exists(actionsOf(root, query, cb)));
    }

    /** The newest entry of the vehicle (highest id) has this action type. */
    static Specification<Vehicle> currentActionIs(ActionType actionType) {
        return (root, query, cb) -> {
            Subquery<Long> match = query.subquery(Long.class);
            Root<AgingAction> action = match.from(AgingAction.class);

            Subquery<Long> newest = match.subquery(Long.class);
            Root<AgingAction> other = newest.from(AgingAction.class);
            newest.select(cb.max(other.<Long>get("id")))
                    .where(cb.equal(other.get("vehicleId"), action.get("vehicleId")));

            match.select(action.<Long>get("id")).where(
                    cb.equal(action.get("vehicleId"), root.get("id")),
                    cb.equal(action.get("actionType"), actionType),
                    cb.equal(action.get("id"), newest));
            return cb.exists(match);
        };
    }

    private static Subquery<Long> actionsOf(Root<Vehicle> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
        Subquery<Long> subquery = query.subquery(Long.class);
        Root<AgingAction> action = subquery.from(AgingAction.class);
        subquery.select(action.<Long>get("id")).where(cb.equal(action.get("vehicleId"), root.get("id")));
        return subquery;
    }
}


