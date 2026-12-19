package com.vehicle.inventory.support;

import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

public class TestDataFactory {
    private static final AtomicLong VIN_SEQUENCE = new AtomicLong();

    private TestDataFactory() {
    }

    public static Dealership dealership() {
        return new Dealership("Test Dealership", "UTC");
    }

    public static Vehicle vehicle(Long dealershipId, VehicleStatus status, LocalDate stockInDate) {
        return vehicle(dealershipId, uniqueVin(), status, stockInDate);
    }

    public static Vehicle vehicle(Long dealershipId, String vin, VehicleStatus status, LocalDate stockInDate) {
        return new Vehicle(dealershipId, vin, "Toyota", "Corolla", 2024,
                new BigDecimal("25000.00"), stockInDate, status);
    }

    // "TST" + 14 digits = 17 characters
    private static String uniqueVin() {
        return "TST" + String.format("%014d", VIN_SEQUENCE.incrementAndGet());
    }
}
