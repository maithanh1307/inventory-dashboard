package com.vehicle.inventory.actions;

import com.vehicle.inventory.actions.dto.LogActionRequest;
import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.service.AgingActionService;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.support.AbstractApiIT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AgingActionConcurrencyIT extends AbstractApiIT {

    @Autowired
    private AgingActionService agingActionService;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private Dealership dealership;
    private Vehicle vehicle;

    @BeforeEach
    void createCommittedData() {
        dealership = newDealership();          // each repository call commits on its own here
        vehicle = newVehicle(dealership, 120);
    }

    @AfterEach
    void cleanUp() {
        actions.deleteAll(actions.findByVehicleIdOrderByCreatedAtDescIdDesc(vehicle.getId()));
        vehicles.deleteById(vehicle.getId());
        dealerships.deleteById(dealership.getId());
    }

    @Test
    void actionIsRejectedWhenTheVehicleIsSoldBeforeTheTransactionCommits() {
        TransactionTemplate loggingRequest = new TransactionTemplate(transactionManager);
        TransactionTemplate otherRequest = new TransactionTemplate(transactionManager);
        otherRequest.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        assertThatThrownBy(() -> loggingRequest.executeWithoutResult(status -> {
            // Request A: checks the vehicle (still in stock) and inserts the action...
            agingActionService.logAction(dealership.getId(), vehicle.getId(),
                    new LogActionRequest(ActionType.UNDER_REVIEW, "checking"), "alice");

            // ...but before A commits, request B sells the vehicle and commits first.
            otherRequest.executeWithoutResult(inner -> {
                Vehicle sold = vehicles.findById(vehicle.getId()).orElseThrow();
                sold.setStatus(VehicleStatus.SOLD);
                vehicles.saveAndFlush(sold);
            });
        })).isInstanceOf(OptimisticLockingFailureException.class);   // the API maps this to 409

        assertThat(actions.findByVehicleIdOrderByCreatedAtDescIdDesc(vehicle.getId())).isEmpty();
    }

    @Test
    void actionIsSavedWhenNothingChangesTheVehicleMeanwhile() {
        TransactionTemplate loggingRequest = new TransactionTemplate(transactionManager);

        loggingRequest.executeWithoutResult(status -> agingActionService.logAction(
                dealership.getId(), vehicle.getId(), new LogActionRequest(ActionType.UNDER_REVIEW, "ok"), "alice"));

        assertThat(actions.findByVehicleIdOrderByCreatedAtDescIdDesc(vehicle.getId())).hasSize(1);
    }
}

