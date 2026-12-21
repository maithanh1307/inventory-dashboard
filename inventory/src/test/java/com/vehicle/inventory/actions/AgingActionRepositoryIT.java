package com.vehicle.inventory.actions;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.actions.repository.AgingActionRepository;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.repository.DealershipRepository;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.repository.VehicleRepository;
import com.vehicle.inventory.support.AbstractIntegrationTest;
import com.vehicle.inventory.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class AgingActionRepositoryIT extends AbstractIntegrationTest {
    @Autowired
    private DealershipRepository dealerships;

    @Autowired
    private VehicleRepository vehicles;

    @Autowired
    private AgingActionRepository actions;

    private Vehicle newVehicle() {
        Dealership dealership = dealerships.save(TestDataFactory.dealership());
        return vehicles.save(TestDataFactory.vehicle(
                dealership.getId(), VehicleStatus.IN_STOCK, LocalDate.now().minusDays(120)));
    }

    @Test
    void historyIsReturnedNewestFirst() {
        Vehicle vehicle = newVehicle();
        AgingAction first = actions.save(
                new AgingAction(vehicle.getId(), ActionType.UNDER_REVIEW, "first", "manager"));
        AgingAction second = actions.save(
                new AgingAction(vehicle.getId(), ActionType.PRICE_REDUCTION_PLANNED, "second", "manager"));

        List<AgingAction> history = actions.findByVehicleIdOrderByCreatedAtDescIdDesc(vehicle.getId());

        assertThat(history).extracting(AgingAction::getId)
                .containsExactly(second.getId(), first.getId());
    }

    @Test
    void latestActionIsTheMostRecentEntry() {
        Vehicle vehicle = newVehicle();
        actions.save(new AgingAction(vehicle.getId(), ActionType.UNDER_REVIEW, null, "manager"));
        AgingAction latest = actions.save(
                new AgingAction(vehicle.getId(), ActionType.PRICE_REDUCED, "done", "manager"));

        AgingAction current = actions.findFirstByVehicleIdOrderByCreatedAtDescIdDesc(vehicle.getId())
                .orElseThrow();

        assertThat(current.getId()).isEqualTo(latest.getId());
        assertThat(current.getActionType()).isEqualTo(ActionType.PRICE_REDUCED);
    }

    @Test
    void vehicleWithoutActionsHasNoCurrentAction() {
        Vehicle vehicle = newVehicle();

        assertThat(actions.findFirstByVehicleIdOrderByCreatedAtDescIdDesc(vehicle.getId())).isEmpty();
        assertThat(actions.findByVehicleIdOrderByCreatedAtDescIdDesc(vehicle.getId())).isEmpty();
    }

    @Test
    void actionForUnknownVehicleIsRejectedByTheDatabase() {
        AgingAction orphan = new AgingAction(999_999_999L, ActionType.UNDER_REVIEW, null, "manager");

        assertThatThrownBy(() -> actions.saveAndFlush(orphan))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
