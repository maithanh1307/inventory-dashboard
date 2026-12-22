package com.vehicle.inventory.actions;

import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.support.AbstractApiIT;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AgingActionApiIT extends AbstractApiIT {

    private String actionsUrl(Dealership dealership, Vehicle vehicle) {
        return "/api/v1/dealerships/" + dealership.getId() + "/vehicles/" + vehicle.getId() + "/actions";
    }

    private String body(String type, String note, String loggedBy) {
        return "{\"actionType\":\"" + type + "\",\"note\":" + (note == null ? "null" : "\"" + note + "\"")
                + ",\"loggedBy\":\"" + loggedBy + "\"}";
    }

    // ---------- T-16: log an action ----------

    @Test
    void logsAnActionForAnAgingVehicle() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("PRICE_REDUCTION_PLANNED", "Reduce by 8%", "manager")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.vehicleId").value(vehicle.getId()))
                .andExpect(jsonPath("$.actionType").value("PRICE_REDUCTION_PLANNED"))
                .andExpect(jsonPath("$.note").value("Reduce by 8%"))
                .andExpect(jsonPath("$.loggedBy").value("manager"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void vehicleOfExactlyNinetyDaysIsRejectedButNinetyOneIsAccepted() throws Exception {
        Dealership dealership = newDealership();
        Vehicle ninety = newVehicle(dealership, 90);
        Vehicle ninetyOne = newVehicle(dealership, 91);

        mockMvc.perform(post(actionsUrl(dealership, ninety))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("UNDER_REVIEW", null, "manager")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("BUSINESS_RULE_VIOLATION"));

        mockMvc.perform(post(actionsUrl(dealership, ninetyOne))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("UNDER_REVIEW", null, "manager")))
                .andExpect(status().isCreated());
    }

    @Test
    void rejectedActionIsNotSaved() throws Exception {
        Dealership dealership = newDealership();
        Vehicle fresh = newVehicle(dealership, 10);

        mockMvc.perform(post(actionsUrl(dealership, fresh))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("UNDER_REVIEW", null, "manager")));

        mockMvc.perform(get(actionsUrl(dealership, fresh)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void soldVehicleIsAConflict() throws Exception {
        Dealership dealership = newDealership();
        Vehicle sold = newVehicle(dealership, "Honda", "Civic", 300, VehicleStatus.SOLD);

        mockMvc.perform(post(actionsUrl(dealership, sold))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("UNDER_REVIEW", null, "manager")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CONFLICT"));
    }

    @Test
    void vehicleOfAnotherDealershipIsNotFound() throws Exception {
        Dealership mine = newDealership();
        Dealership other = newDealership();
        Vehicle theirs = newVehicle(other, 200);

        mockMvc.perform(post(actionsUrl(mine, theirs))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("UNDER_REVIEW", null, "manager")))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownVehicleIsNotFound() throws Exception {
        Dealership dealership = newDealership();

        mockMvc.perform(post("/api/v1/dealerships/" + dealership.getId() + "/vehicles/999999999/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("UNDER_REVIEW", null, "manager")))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingFieldsAreReportedPerField() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loggedBy\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors.actionType").exists())
                .andExpect(jsonPath("$.errors.loggedBy").exists());
    }

    @Test
    void tooLongNoteIsRejected() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("UNDER_REVIEW", "x".repeat(501), "manager")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.note").exists());
    }

    @Test
    void unknownActionTypeIsRejected() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("MAKE_IT_DISAPPEAR", null, "manager")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonIsRejected() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest());
    }

    // ---------- T-17: history ----------

    @Test
    void historyIsNewestFirstAndKeepsEveryEntry() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle)).contentType(MediaType.APPLICATION_JSON)
                .content(body("UNDER_REVIEW", "first", "manager")));
        mockMvc.perform(post(actionsUrl(dealership, vehicle)).contentType(MediaType.APPLICATION_JSON)
                .content(body("PRICE_REDUCED", "second", "manager")));

        mockMvc.perform(get(actionsUrl(dealership, vehicle)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].note").value("second"))
                .andExpect(jsonPath("$[1].note").value("first"));
    }

    @Test
    void submittingTheSameActionTwiceCreatesTwoEntries() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post(actionsUrl(dealership, vehicle)).contentType(MediaType.APPLICATION_JSON)
                    .content(body("UNDER_REVIEW", "same", "manager")));
        }

        mockMvc.perform(get(actionsUrl(dealership, vehicle)))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void vehicleWithoutActionsHasAnEmptyHistory() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(get(actionsUrl(dealership, vehicle)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void historyOfAnotherDealershipsVehicleIsNotFound() throws Exception {
        Dealership mine = newDealership();
        Dealership other = newDealership();
        Vehicle theirs = newVehicle(other, 200);

        mockMvc.perform(get(actionsUrl(mine, theirs)))
                .andExpect(status().isNotFound());
    }

    // ---------- T-18: current action in the list ----------

    @Test
    void inventoryListShowsTheLatestActionOfEachVehicle() throws Exception {
        Dealership dealership = newDealership();
        Vehicle withActions = newVehicle(dealership, 200);
        newVehicle(dealership, 100);   // aging, no action
        newVehicle(dealership, 10);    // not aging

        mockMvc.perform(post(actionsUrl(dealership, withActions)).contentType(MediaType.APPLICATION_JSON)
                .content(body("UNDER_REVIEW", "first", "manager")));
        mockMvc.perform(post(actionsUrl(dealership, withActions)).contentType(MediaType.APPLICATION_JSON)
                .content(body("PRICE_REDUCTION_PLANNED", "second", "manager")));

        mockMvc.perform(get("/api/v1/dealerships/" + dealership.getId() + "/vehicles"))
                .andExpect(jsonPath("$.content[0].ageInDays").value(200))
                .andExpect(jsonPath("$.content[0].currentAction.actionType").value("PRICE_REDUCTION_PLANNED"))
                .andExpect(jsonPath("$.content[0].currentAction.note").value("second"))
                .andExpect(jsonPath("$.content[1].currentAction").doesNotExist())
                .andExpect(jsonPath("$.content[2].currentAction").doesNotExist());
    }
}

