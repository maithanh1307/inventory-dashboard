package com.vehicle.inventory.inventory;

import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.support.AbstractApiIT;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FilterOptionsApiIT extends AbstractApiIT {

    private String url(Dealership dealership) {
        return "/api/v1/dealerships/" + dealership.getId() + "/inventory/filters";
    }

    @Test
    void listsDistinctMakesAndModelsSorted() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, "Toyota", "Corolla", 10, VehicleStatus.IN_STOCK);
        newVehicle(dealership, "Toyota", "Corolla", 20, VehicleStatus.IN_STOCK);   // duplicate pair
        newVehicle(dealership, "Toyota", "Camry", 30, VehicleStatus.IN_STOCK);
        newVehicle(dealership, "Honda", "Civic", 40, VehicleStatus.RESERVED);

        mockMvc.perform(get(url(dealership)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.makes.length()").value(2))
                .andExpect(jsonPath("$.makes[0]").value("Honda"))
                .andExpect(jsonPath("$.makes[1]").value("Toyota"))
                .andExpect(jsonPath("$.modelsByMake.Honda.length()").value(1))
                .andExpect(jsonPath("$.modelsByMake.Toyota.length()").value(2))
                .andExpect(jsonPath("$.modelsByMake.Toyota[0]").value("Camry"))
                .andExpect(jsonPath("$.modelsByMake.Toyota[1]").value("Corolla"));
    }

    @Test
    void soldVehiclesAndOtherDealershipsAreNotIncluded() throws Exception {
        Dealership mine = newDealership();
        Dealership other = newDealership();
        newVehicle(mine, "Toyota", "Corolla", 10, VehicleStatus.IN_STOCK);
        newVehicle(mine, "Ford", "Focus", 10, VehicleStatus.SOLD);
        newVehicle(other, "BMW", "X3", 10, VehicleStatus.IN_STOCK);

        mockMvc.perform(get(url(mine)))
                .andExpect(jsonPath("$.makes.length()").value(1))
                .andExpect(jsonPath("$.makes[0]").value("Toyota"));
    }

    @Test
    void emptyDealershipHasNoOptions() throws Exception {
        mockMvc.perform(get(url(newDealership())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.makes.length()").value(0));
    }

    @Test
    void unknownDealershipIsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/dealerships/999999999/inventory/filters"))
                .andExpect(status().isNotFound());
    }
}
