package com.vehicle.inventory.inventory;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class VehicleRepositoryIT extends AbstractIntegrationTest {
    private static final LocalDate STOCK_IN = LocalDate.now().minusDays(100);

    @Autowired
    private DealershipRepository dealerships;

    @Autowired
    private VehicleRepository vehicles;

    @Test
    void vehicleIsOnlyVisibleThroughItsOwnDealership() {
        Dealership a = dealerships.save(TestDataFactory.dealership());
        Dealership b = dealerships.save(TestDataFactory.dealership());
        Vehicle vehicle = vehicles.save(TestDataFactory.vehicle(a.getId(), VehicleStatus.IN_STOCK, STOCK_IN));

        assertThat(vehicles.findByIdAndDealershipId(vehicle.getId(), a.getId())).isPresent();
        assertThat(vehicles.findByIdAndDealershipId(vehicle.getId(), b.getId())).isEmpty();
    }

    @Test
    void statusFilterExcludesSoldVehicles() {
        Dealership dealership = dealerships.save(TestDataFactory.dealership());
        vehicles.save(TestDataFactory.vehicle(dealership.getId(), VehicleStatus.IN_STOCK, STOCK_IN));
        vehicles.save(TestDataFactory.vehicle(dealership.getId(), VehicleStatus.SOLD, STOCK_IN));

        Page<Vehicle> page = vehicles.findByDealershipIdAndStatusIn(
                dealership.getId(), List.of(VehicleStatus.IN_STOCK), PageRequest.of(0, 10));

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getStatus()).isEqualTo(VehicleStatus.IN_STOCK);
    }

    @Test
    void savedVehicleKeepsItsValues() {
        Dealership dealership = dealerships.save(TestDataFactory.dealership());
        Vehicle saved = vehicles.saveAndFlush(
                TestDataFactory.vehicle(dealership.getId(), VehicleStatus.RESERVED, STOCK_IN));

        Vehicle loaded = vehicles.findById(saved.getId()).orElseThrow();

        assertThat(loaded.getStatus()).isEqualTo(VehicleStatus.RESERVED);
        assertThat(loaded.getStockInDate()).isEqualTo(STOCK_IN);
        assertThat(loaded.getPrice()).isEqualByComparingTo(new BigDecimal("25000.00"));
        assertThat(loaded.getCreatedAt()).isNotNull();
    }

    @Test
    void duplicateVinIsRejectedByTheDatabase() {
        Dealership dealership = dealerships.save(TestDataFactory.dealership());
        vehicles.saveAndFlush(TestDataFactory.vehicle(
                dealership.getId(), "DUP00000000000001", VehicleStatus.IN_STOCK, STOCK_IN));

        Vehicle duplicate = TestDataFactory.vehicle(
                dealership.getId(), "DUP00000000000001", VehicleStatus.IN_STOCK, STOCK_IN);

        assertThatThrownBy(() -> vehicles.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void vehicleWithUnknownDealershipIsRejectedByTheDatabase() {
        Vehicle orphan = TestDataFactory.vehicle(999_999_999L, VehicleStatus.IN_STOCK, STOCK_IN);

        assertThatThrownBy(() -> vehicles.saveAndFlush(orphan))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
