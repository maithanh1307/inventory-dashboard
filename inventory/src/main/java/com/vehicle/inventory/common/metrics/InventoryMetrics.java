package com.vehicle.inventory.common.metrics;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.aging.service.AgingPolicy;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.repository.VehicleRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.LocalDate;

@Component
public class InventoryMetrics {

    private final MeterRegistry registry;
    private final VehicleRepository vehicleRepository;
    private final AgingPolicy agingPolicy;
    private final Clock clock;

    public InventoryMetrics(MeterRegistry registry, VehicleRepository vehicleRepository,
                            AgingPolicy agingPolicy, Clock clock) {
        this.registry = registry;
        this.vehicleRepository = vehicleRepository;
        this.agingPolicy = agingPolicy;
        this.clock = clock;

        // Read from the database each time Prometheus scrapes. If the database is down,
        // Micrometer reports NaN for this gauge instead of failing the scrape.
        Gauge.builder("inventory.aging.vehicles", this, InventoryMetrics::countAgingVehicles)
                .description("Vehicles in inventory for more than the aging threshold (all dealerships, UTC date)")
                .register(registry);
    }

    /** Counted only after the transaction commits, so a rolled-back action is never counted. */
    public void actionLogged(ActionType actionType) {
        Runnable count = () -> Counter.builder("inventory.actions.logged")
                .description("Actions logged by managers on aging vehicles")
                .tag("actionType", actionType.name())
                .register(registry)
                .increment();

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    count.run();
                }
            });
        } else {
            count.run();
        }
    }

    private double countAgingVehicles() {
        LocalDate cutoff = agingPolicy.agingCutoff(LocalDate.now(clock));
        return vehicleRepository.countByStatusInAndStockInDateBefore(VehicleStatus.INVENTORY, cutoff);
    }
}

