package com.vehicle.inventory.inventory;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.support.AbstractApiIT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ActionFilterApiIT extends AbstractApiIT {

    private Dealership dealership;

    @BeforeEach
    void createData() {
        dealership = newDealership();
        Vehicle v200 = newVehicle(dealership, 200);
        Vehicle v150 = newVehicle(dealership, 150);
        newVehicle(dealership, 100);
        newVehicle(dealership, 10);

        actions.save(new AgingAction(v200.getId(), ActionType.UNDER_REVIEW, null, "alice"));
        actions.save(new AgingAction(v200.getId(), ActionType.PRICE_REDUCED, null, "alice"));
        actions.save(new AgingAction(v150.getId(), ActionType.UNDER_REVIEW, null, "alice"));
    }

    private String url() {
        return "/api/v1/dealerships/" + dealership.getId() + "/vehicles";
    }

    @Test
    void agingVehiclesWithoutAnyActionYet() throws Exception {
        mockMvc.perform(get(url()).param("aging", "true").param("hasAction", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].ageInDays").value(100));
    }

    @Test
    void allVehiclesWithoutAnyAction() throws Exception {
        mockMvc.perform(get(url()).param("hasAction", "false"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].ageInDays").value(100))
                .andExpect(jsonPath("$.content[1].ageInDays").value(10));
    }

    @Test
    void vehiclesWithAtLeastOneAction() throws Exception {
        mockMvc.perform(get(url()).param("hasAction", "true"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].ageInDays").value(200))
                .andExpect(jsonPath("$.content[1].ageInDays").value(150));
    }

    @Test
    void actionTypeMatchesTheCurrentActionNotAnOlderOne() throws Exception {
        // v200 once was UNDER_REVIEW but is now PRICE_REDUCED, so only v150 is UNDER_REVIEW.
        mockMvc.perform(get(url()).param("actionType", "UNDER_REVIEW"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].ageInDays").value(150));

        mockMvc.perform(get(url()).param("actionType", "PRICE_REDUCED"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].ageInDays").value(200));
    }

    @Test
    void actionTypeWithNoMatchGivesAnEmptyPage() throws Exception {
        mockMvc.perform(get(url()).param("actionType", "TRANSFER_TO_OTHER_DEALER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void actionFiltersCombineWithTheOtherFilters() throws Exception {
        mockMvc.perform(get(url()).param("actionType", "UNDER_REVIEW").param("minAgeDays", "180"))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void actionTypeTogetherWithNoActionIsRejected() throws Exception {
        mockMvc.perform(get(url()).param("actionType", "UNDER_REVIEW").param("hasAction", "false"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILTER"));
    }

    @Test
    void unknownActionTypeIsRejected() throws Exception {
        mockMvc.perform(get(url()).param("actionType", "MAKE_IT_DISAPPEAR"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void totalsStayCorrectWithTheSubqueryFilters() throws Exception {
        // the count query of the page must apply the same filter
        mockMvc.perform(get(url()).param("hasAction", "true").param("size", "1"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));
    }
}
