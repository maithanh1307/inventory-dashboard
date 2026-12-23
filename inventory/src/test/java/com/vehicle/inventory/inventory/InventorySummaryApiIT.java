package com.vehicle.inventory.inventory;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.support.AbstractApiIT;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InventorySummaryApiIT extends AbstractApiIT {

    private String url(Dealership dealership) {
        return "/api/v1/dealerships/" + dealership.getId() + "/inventory/summary";
    }

    @Test
    void summarisesTotalsAgingAverageAndActionBreakdown() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, 10);
        newVehicle(dealership, 50);
        Vehicle v100 = newVehicle(dealership, 100);
        newVehicle(dealership, 150);                      // aging, no action
        Vehicle v200 = newVehicle(dealership, 200);
        newVehicle(dealership, "Honda", "Civic", 400, VehicleStatus.SOLD);   // sold: ignored everywhere

        actions.save(new AgingAction(v100.getId(), ActionType.UNDER_REVIEW, null, "alice"));
        actions.save(new AgingAction(v200.getId(), ActionType.UNDER_REVIEW, null, "alice"));
        actions.save(new AgingAction(v200.getId(), ActionType.PRICE_REDUCTION_PLANNED, null, "alice")); // current

        mockMvc.perform(get(url(dealership)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVehicles").value(5))
                .andExpect(jsonPath("$.agingVehicles").value(3))
                .andExpect(jsonPath("$.agingPercentage").value(60.0))
                .andExpect(jsonPath("$.averageAgeDays").value(102.0))          // (10+50+100+150+200) / 5
                .andExpect(jsonPath("$.agingWithoutAction").value(1))
                .andExpect(jsonPath("$.agingByCurrentAction.UNDER_REVIEW").value(1))
                .andExpect(jsonPath("$.agingByCurrentAction.PRICE_REDUCTION_PLANNED").value(1))
                .andExpect(jsonPath("$.agingByCurrentAction.PRICE_REDUCED").value(0));
    }

    @Test
    void emptyDealershipGivesZeros() throws Exception {
        mockMvc.perform(get(url(newDealership())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVehicles").value(0))
                .andExpect(jsonPath("$.agingVehicles").value(0))
                .andExpect(jsonPath("$.agingPercentage").value(0.0))
                .andExpect(jsonPath("$.averageAgeDays").value(0.0))
                .andExpect(jsonPath("$.agingWithoutAction").value(0));
    }

    @Test
    void vehicleOfExactlyNinetyDaysIsNotCountedAsAging() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, 90);
        newVehicle(dealership, 91);

        mockMvc.perform(get(url(dealership)))
                .andExpect(jsonPath("$.totalVehicles").value(2))
                .andExpect(jsonPath("$.agingVehicles").value(1));
    }

    @Test
    void unknownDealershipIsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/dealerships/999999999/inventory/summary"))
                .andExpect(status().isNotFound());
    }
}

