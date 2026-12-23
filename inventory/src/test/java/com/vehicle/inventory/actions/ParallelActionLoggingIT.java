package com.vehicle.inventory.actions;

import com.vehicle.inventory.actions.dto.LogActionRequest;
import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.actions.service.AgingActionService;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.support.AbstractApiIT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ParallelActionLoggingIT extends AbstractApiIT {

    private static final int MANAGERS = 8;

    @Autowired
    private AgingActionService agingActionService;

    private Dealership dealership;
    private Vehicle vehicle;

    @BeforeEach
    void createCommittedData() {
        dealership = newDealership();
        vehicle = newVehicle(dealership, 150);
    }

    @AfterEach
    void cleanUp() {
        actions.deleteAll(actions.findByVehicleIdOrderByCreatedAtDescIdDesc(vehicle.getId()));
        vehicles.deleteById(vehicle.getId());
        dealerships.deleteById(dealership.getId());
    }

    @Test
    void everyParallelActionIsStoredAndTheHistoryStaysOrdered() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(MANAGERS);
        CountDownLatch startTogether = new CountDownLatch(1);
        List<Future<?>> results = new ArrayList<>();

        for (int i = 0; i < MANAGERS; i++) {
            int manager = i;
            results.add(pool.submit(() -> {
                startTogether.await();
                return agingActionService.logAction(dealership.getId(), vehicle.getId(),
                        new LogActionRequest(ActionType.UNDER_REVIEW, "note " + manager), "manager-" + manager);
            }));
        }
        startTogether.countDown();
        for (Future<?> result : results) {
            result.get(30, TimeUnit.SECONDS);      // rethrows if any request failed
        }
        pool.shutdown();

        List<AgingAction> history = actions.findByVehicleIdOrderByCreatedAtDescIdDesc(vehicle.getId());
        assertThat(history).hasSize(MANAGERS);
        assertThat(history).extracting(AgingAction::getNote).doesNotHaveDuplicates();
        assertThat(history).extracting(AgingAction::getCreatedAt)
                .isSortedAccordingTo(Comparator.<LocalDateTime>reverseOrder());
    }
}
