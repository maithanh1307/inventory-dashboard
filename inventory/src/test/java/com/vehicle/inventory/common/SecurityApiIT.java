package com.vehicle.inventory.common;

import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.support.AbstractApiIT;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityApiIT extends AbstractApiIT {

    private static final String BODY = "{\"actionType\":\"UNDER_REVIEW\",\"note\":\"checking\"}";

    private String actionsUrl(Dealership dealership, Vehicle vehicle) {
        return "/api/v1/dealerships/" + dealership.getId() + "/vehicles/" + vehicle.getId() + "/actions";
    }

    @Test
    void noHeadersMeans401() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle)).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    void roleWithoutNameMeans401() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle)).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Role", "MANAGER").content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unsafeNameMeans401() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle)).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Name", "<script>alert(1)</script>").header("X-User-Role", "MANAGER")
                        .content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void viewerMeans403AndNothingIsSaved() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle)).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Name", "vera").header("X-User-Role", "VIEWER").content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));

        mockMvc.perform(get(actionsUrl(dealership, vehicle)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void unknownRoleMeans403() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle)).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Name", "eve").header("X-User-Role", "ADMIN").content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerIsAcceptedAndRecordedAsTheAuthor() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle)).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Name", "alice").header("X-User-Role", "manager").content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.loggedBy").value("alice"));
    }

    @Test
    void authorInTheBodyIsIgnored() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(post(actionsUrl(dealership, vehicle)).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Name", "alice").header("X-User-Role", "MANAGER")
                        .content("{\"actionType\":\"UNDER_REVIEW\",\"loggedBy\":\"mallory\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.loggedBy").value("alice"));
    }

    @Test
    void readingNeedsNoHeaders() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);

        mockMvc.perform(get("/api/v1/dealerships/" + dealership.getId() + "/vehicles"))
                .andExpect(status().isOk());
        mockMvc.perform(get(actionsUrl(dealership, vehicle)))
                .andExpect(status().isOk());
    }
}
