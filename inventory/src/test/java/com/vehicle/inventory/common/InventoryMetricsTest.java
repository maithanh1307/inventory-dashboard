package com.vehicle.inventory.common;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.aging.service.AgingPolicy;
import com.vehicle.inventory.common.config.AgingProperties;
import com.vehicle.inventory.common.metrics.InventoryMetrics;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.repository.VehicleRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InventoryMetricsTest {

    private final MeterRegistry registry = new SimpleMeterRegistry();
    private final VehicleRepository vehicleRepository = mock(VehicleRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-21T12:00:00Z"), ZoneOffset.UTC);
    private final InventoryMetrics metrics = new InventoryMetrics(
            registry, vehicleRepository, new AgingPolicy(new AgingProperties(90), clock), clock);

    @Test
    void countsLoggedActionsPerType() {
        metrics.actionLogged(ActionType.PRICE_REDUCED);
        metrics.actionLogged(ActionType.PRICE_REDUCED);
        metrics.actionLogged(ActionType.UNDER_REVIEW);

        assertThat(registry.get("inventory.actions.logged").tag("actionType", "PRICE_REDUCED").counter().count())
                .isEqualTo(2.0);
        assertThat(registry.get("inventory.actions.logged").tag("actionType", "UNDER_REVIEW").counter().count())
                .isEqualTo(1.0);
    }

    @Test
    void agingGaugeReadsTheCurrentCountFromTheDatabase() {
        LocalDate cutoff = LocalDate.of(2026, 12, 21).minusDays(90);
        when(vehicleRepository.countByStatusInAndStockInDateBefore(List.of(VehicleStatus.IN_STOCK),
                cutoff)).thenReturn(7L);

        assertThat(registry.get("inventory.aging.vehicles").gauge().value()).isEqualTo(7.0);
    }
}

