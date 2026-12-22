package com.vehicle.inventory.support;

import com.vehicle.inventory.actions.repository.AgingActionRepository;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.repository.DealershipRepository;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;
public abstract class AbstractApiIT extends AbstractIntegrationTest {

    private static final AtomicLong VIN_SEQUENCE = new AtomicLong();

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    protected DealershipRepository dealerships;
    @Autowired
    protected VehicleRepository vehicles;
    @Autowired
    protected AgingActionRepository actions;
    @Autowired
    protected Clock clock;

    protected MockMvc mockMvc;

    @BeforeEach
    void setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    protected Dealership newDealership() {
        return dealerships.save(new Dealership("Api Test Dealership", "UTC"));
    }

    protected Vehicle newVehicle(Dealership dealership, int ageInDays) {
        return newVehicle(dealership, "Toyota", "Corolla", ageInDays, VehicleStatus.IN_STOCK);
    }

    protected Vehicle newVehicle(Dealership dealership, String make, String model,
                                 int ageInDays, VehicleStatus status) {
        String vin = "API" + String.format("%014d", VIN_SEQUENCE.incrementAndGet()); // 17 characters
        LocalDate stockIn = LocalDate.now(clock).minusDays(ageInDays);
        return vehicles.save(new Vehicle(dealership.getId(), vin, make, model, 2024,
                new BigDecimal("25000.00"), stockIn, status));
    }
}

