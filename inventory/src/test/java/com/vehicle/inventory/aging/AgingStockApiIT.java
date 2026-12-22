package com.vehicle.inventory.aging;

import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.support.AbstractApiIT;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AgingStockApiIT extends AbstractApiIT {

    private String agingUrl(Dealership dealership) {
        return "/api/v1/dealerships/" + dealership.getId() + "/vehicles/aging";
    }

    @Test
    void returnsOnlyVehiclesOlderThanNinetyDaysOldestFirst() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, 30);
        newVehicle(dealership, 89);
        newVehicle(dealership, 90);
        newVehicle(dealership, 91);
        newVehicle(dealership, 400);
        newVehicle(dealership, 150);

        mockMvc.perform(get(agingUrl(dealership)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].ageInDays").value(400))
                .andExpect(jsonPath("$.content[1].ageInDays").value(150))
                .andExpect(jsonPath("$.content[2].ageInDays").value(91))
                .andExpect(jsonPath("$.content[0].aging").value(true));
    }

    @Test
    void soldVehiclesAreNotAgingStock() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, "Honda", "Civic", 300, VehicleStatus.SOLD);

        mockMvc.perform(get(agingUrl(dealership)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void canNarrowDownByMake() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, "Toyota", "Corolla", 200, VehicleStatus.IN_STOCK);
        newVehicle(dealership, "Honda", "Civic", 200, VehicleStatus.IN_STOCK);

        mockMvc.perform(get(agingUrl(dealership)).param("make", "honda"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].make").value("Honda"));
    }

    @Test
    void dealershipWithoutAgingStockGetsAnEmptyPage() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, 10);

        mockMvc.perform(get(agingUrl(dealership)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void unknownDealershipIsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/dealerships/999999999/vehicles/aging"))
                .andExpect(status().isNotFound());
    }
}

