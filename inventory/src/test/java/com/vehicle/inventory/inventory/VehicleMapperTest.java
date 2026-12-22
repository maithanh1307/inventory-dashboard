package com.vehicle.inventory.inventory;

import com.vehicle.inventory.actions.dto.CurrentActionSummary;
import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.aging.dto.AgingInfo;
import com.vehicle.inventory.inventory.dto.VehicleResponse;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.mapper.VehicleMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class VehicleMapperTest {

    private Vehicle vehicle() {
        Vehicle vehicle = new Vehicle(7L, "TST00000000000001", "Toyota", "Corolla", 2024,
                new BigDecimal("25000.00"), LocalDate.of(2026, 1, 1), VehicleStatus.IN_STOCK);
        ReflectionTestUtils.setField(vehicle, "id", 1L);
        vehicle.setColour("White");
        vehicle.setTrimLevel("SE");
        return vehicle;
    }

    @Test
    void copiesVehicleDataAndAddsAgingInfoAndCurrentAction() {
        CurrentActionSummary current = new CurrentActionSummary(
                ActionType.UNDER_REVIEW, "checking", "manager", Instant.parse("2026-12-01T10:00:00Z"));

        VehicleResponse response = VehicleMapper.toResponse(vehicle(), new AgingInfo(120, true), current);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.vin()).isEqualTo("TST00000000000001");
        assertThat(response.make()).isEqualTo("Toyota");
        assertThat(response.model()).isEqualTo("Corolla");
        assertThat(response.modelYear()).isEqualTo(2024);
        assertThat(response.trimLevel()).isEqualTo("SE");
        assertThat(response.colour()).isEqualTo("White");
        assertThat(response.price()).isEqualByComparingTo("25000.00");
        assertThat(response.currency()).isEqualTo("USD");
        assertThat(response.stockInDate()).isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(response.status()).isEqualTo(VehicleStatus.IN_STOCK);
        assertThat(response.ageInDays()).isEqualTo(120);
        assertThat(response.aging()).isTrue();
        assertThat(response.currentAction()).isSameAs(current);
    }

    @Test
    void currentActionCanBeNull() {
        VehicleResponse response = VehicleMapper.toResponse(vehicle(), new AgingInfo(10, false), null);

        assertThat(response.aging()).isFalse();
        assertThat(response.currentAction()).isNull();
    }
}

