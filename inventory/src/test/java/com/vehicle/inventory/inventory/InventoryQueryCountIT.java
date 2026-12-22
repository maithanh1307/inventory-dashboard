package com.vehicle.inventory.inventory;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.dto.VehicleFilterRequest;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.service.InventoryService;
import com.vehicle.inventory.support.AbstractApiIT;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
class InventoryQueryCountIT extends AbstractApiIT {

    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private EntityManagerFactory entityManagerFactory;
    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void statementCountDoesNotGrowWithTheNumberOfVehicles() {
        long withTwo = statementsForListing(2);
        long withTen = statementsForListing(10);

        assertThat(withTwo).as("statements with 2 vehicles").isPositive();   // proves statistics are on
        assertThat(withTen).as("statements with 10 vehicles").isEqualTo(withTwo);
    }

    private long statementsForListing(int vehicleCount) {
        Dealership dealership = newDealership();
        for (int i = 0; i < vehicleCount; i++) {
            Vehicle vehicle = newVehicle(dealership, 100 + i);
            actions.save(new AgingAction(vehicle.getId(), ActionType.UNDER_REVIEW, null, "manager"));
        }
        entityManager.flush();
        entityManager.clear();   // force the service to load everything from the database

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        inventoryService.list(dealership.getId(),
                new VehicleFilterRequest(null, null, null, null, null), 0, 20, null);

        return statistics.getPrepareStatementCount();
    }
}

