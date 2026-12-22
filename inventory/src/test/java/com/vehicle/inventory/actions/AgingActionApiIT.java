
package com.vehicle.inventory.actions;

import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.support.AbstractApiIT;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AgingActionApiIT extends AbstractApiIT {

    private String actionsUrl(Dealership dealership, Vehicle vehicle) {
        return "/api/v1/dealerships/" + dealership.getId()
                + "/vehicles/" + vehicle.getId() + "/actions";
    }

    private String body(String type, String note) {
        return "{\"actionType\":\"" + type + "\",\"note\":"
                + (note == null ? "null" : "\"" + note + "\"") + "}";
    }

    /**
     * POST as the manager "manager".
     */
    private ResultActions postAction(
            Dealership dealership,
            Vehicle vehicle,
            String json
    ) throws Exception {
        return mockMvc.perform(
                post(actionsUrl(dealership, vehicle))
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Name", "manager")
                        .header("X-User-Role", "MANAGER")
                        .content(json)
        );
    }

    // ---------- T-16: log an action ----------

    @Test
    void logsAnActionForAnAgingVehicle() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        postAction(
                dealership,
                vehicle,
                body("PRICE_REDUCTION_PLANNED", "Reduce by 8%")
        )
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.vehicleId").value(vehicle.getId()))
                .andExpect(jsonPath("$.actionType").value("PRICE_REDUCTION_PLANNED"))
                .andExpect(jsonPath("$.note").value("Reduce by 8%"))
                .andExpect(jsonPath("$.loggedBy").value("manager"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void vehicleOfExactlyNinetyDaysIsRejectedButNinetyOneIsAccepted()
            throws Exception {

        Dealership dealership = newDealership();
        Vehicle ninety = newVehicle(dealership, 90);
        Vehicle ninetyOne = newVehicle(dealership, 91);

        postAction(dealership, ninety, body("UNDER_REVIEW", null))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode")
                        .value("BUSINESS_RULE_VIOLATION"));

        postAction(dealership, ninetyOne, body("UNDER_REVIEW", null))
                .andExpect(status().isCreated());
    }

    @Test
    void rejectedActionIsNotSaved() throws Exception {
        Dealership dealership = newDealership();
        Vehicle fresh = newVehicle(dealership, 10);

        postAction(dealership, fresh, body("UNDER_REVIEW", null));

        mockMvc.perform(get(actionsUrl(dealership, fresh)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void soldVehicleIsAConflict() throws Exception {
        Dealership dealership = newDealership();
        Vehicle sold = newVehicle(
                dealership,
                "Honda",
                "Civic",
                300,
                VehicleStatus.SOLD
        );

        postAction(dealership, sold, body("UNDER_REVIEW", null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CONFLICT"));
    }

    @Test
    void vehicleOfAnotherDealershipIsNotFound() throws Exception {
        Dealership mine = newDealership();
        Dealership other = newDealership();
        Vehicle theirs = newVehicle(other, 200);

        postAction(mine, theirs, body("UNDER_REVIEW", null))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownVehicleIsNotFound() throws Exception {
        Dealership dealership = newDealership();

        mockMvc.perform(
                        post("/api/v1/dealerships/" + dealership.getId()
                                + "/vehicles/999999999/actions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("X-User-Name", "manager")
                                .header("X-User-Role", "MANAGER")
                                .content(body("UNDER_REVIEW", null))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void missingActionTypeIsReportedPerField() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        postAction(dealership, vehicle, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors.actionType").exists());
    }

    @Test
    void tooLongNoteIsRejected() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        postAction(
                dealership,
                vehicle,
                body("UNDER_REVIEW", "x".repeat(501))
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.note").exists());
    }

    @Test
    void unknownActionTypeIsRejected() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        postAction(
                dealership,
                vehicle,
                body("MAKE_IT_DISAPPEAR", null)
        )
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonIsRejected() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        postAction(dealership, vehicle, "{not json")
                .andExpect(status().isBadRequest());
    }

    // ---------- T-17: history ----------

    @Test
    void historyIsNewestFirstAndKeepsEveryEntry() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        postAction(dealership, vehicle, body("UNDER_REVIEW", "first"));
        postAction(dealership, vehicle, body("PRICE_REDUCED", "second"));

        mockMvc.perform(get(actionsUrl(dealership, vehicle)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].note").value("second"))
                .andExpect(jsonPath("$[1].note").value("first"));
    }

    @Test
    void submittingTheSameActionTwiceCreatesTwoEntries()
            throws Exception {

        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        postAction(dealership, vehicle, body("UNDER_REVIEW", "same"));
        postAction(dealership, vehicle, body("UNDER_REVIEW", "same"));

        mockMvc.perform(get(actionsUrl(dealership, vehicle)))
                .andExpect(status().isOk())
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
    void historyOfAnotherDealershipsVehicleIsNotFound()
            throws Exception {

        Dealership mine = newDealership();
        Dealership other = newDealership();
        Vehicle theirs = newVehicle(other, 200);

        mockMvc.perform(get(actionsUrl(mine, theirs)))
                .andExpect(status().isNotFound());
    }

    // ---------- T-18: current action in the list ----------

    @Test
    void inventoryListShowsTheLatestActionOfEachVehicle()
            throws Exception {

        Dealership dealership = newDealership();

        Vehicle withActions = newVehicle(dealership, 200);
        newVehicle(dealership, 100);  // Aging, no action
        newVehicle(dealership, 10);   // Not aging

        postAction(
                dealership,
                withActions,
                body("UNDER_REVIEW", "first")
        );

        postAction(
                dealership,
                withActions,
                body("PRICE_REDUCTION_PLANNED", "second")
        );

        mockMvc.perform(
                        get("/api/v1/dealerships/" + dealership.getId()
                                + "/vehicles")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ageInDays").value(200))
                .andExpect(jsonPath(
                        "$.content[0].currentAction.actionType"
                ).value("PRICE_REDUCTION_PLANNED"))
                .andExpect(jsonPath(
                        "$.content[0].currentAction.note"
                ).value("second"))
                .andExpect(jsonPath(
                        "$.content[1].currentAction"
                ).doesNotExist())
                .andExpect(jsonPath(
                        "$.content[2].currentAction"
                ).doesNotExist());
    }
}
