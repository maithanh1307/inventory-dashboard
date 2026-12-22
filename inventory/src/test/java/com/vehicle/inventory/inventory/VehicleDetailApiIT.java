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

class VehicleDetailApiIT extends AbstractApiIT {

    private String url(Dealership dealership, Vehicle vehicle) {
        return "/api/v1/dealerships/" + dealership.getId() + "/vehicles/" + vehicle.getId();
    }

    @Test
    void showsTheVehicleItsAgingFlagAndItsFullHistory() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);
        actions.save(new AgingAction(vehicle.getId(), ActionType.UNDER_REVIEW, "first", "alice"));
        actions.save(new AgingAction(vehicle.getId(), ActionType.PRICE_REDUCED, "second", "alice"));

        mockMvc.perform(get(url(dealership, vehicle)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicle.id").value(vehicle.getId()))
                .andExpect(jsonPath("$.vehicle.ageInDays").value(120))
                .andExpect(jsonPath("$.vehicle.aging").value(true))
                .andExpect(jsonPath("$.vehicle.currentAction.actionType").value("PRICE_REDUCED"))
                .andExpect(jsonPath("$.actionHistory.length()").value(2))
                .andExpect(jsonPath("$.actionHistory[0].note").value("second"))
                .andExpect(jsonPath("$.actionHistory[1].note").value("first"));
    }

    @Test
    void vehicleWithoutActionsHasNoCurrentActionAndAnEmptyHistory() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 20);

        mockMvc.perform(get(url(dealership, vehicle)))
                .andExpect(jsonPath("$.vehicle.aging").value(false))
                .andExpect(jsonPath("$.vehicle.currentAction").doesNotExist())
                .andExpect(jsonPath("$.actionHistory.length()").value(0));
    }

    @Test
    void aSoldVehicleCanStillBeViewed() throws Exception {
        Dealership dealership = newDealership();
        Vehicle sold = newVehicle(dealership, "Honda", "Civic", 200, VehicleStatus.SOLD);

        mockMvc.perform(get(url(dealership, sold)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicle.status").value("SOLD"));
    }

    @Test
    void vehicleOfAnotherDealershipIsNotFound() throws Exception {
        Dealership mine = newDealership();
        Dealership other = newDealership();
        Vehicle theirs = newVehicle(other, 100);

        mockMvc.perform(get(url(mine, theirs)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOT_FOUND"));
    }

    @Test
    void unknownVehicleIsNotFound() throws Exception {
        Dealership dealership = newDealership();

        mockMvc.perform(get("/api/v1/dealerships/" + dealership.getId() + "/vehicles/999999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonNumericIdIsABadRequest() throws Exception {
        Dealership dealership = newDealership();

        mockMvc.perform(get("/api/v1/dealerships/" + dealership.getId() + "/vehicles/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void theAgingPathIsNotMistakenForAVehicleId() throws Exception {
        Dealership dealership = newDealership();

        mockMvc.perform(get("/api/v1/dealerships/" + dealership.getId() + "/vehicles/aging"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }
}
