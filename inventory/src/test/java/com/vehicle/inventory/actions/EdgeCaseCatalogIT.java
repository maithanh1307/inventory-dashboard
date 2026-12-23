package com.vehicle.inventory.actions;

import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.support.AbstractApiIT;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EdgeCaseCatalogIT extends AbstractApiIT {


    @Test
    void agingFollowsTheDealershipsTimeZone() throws Exception {
        ZoneId west = ZoneId.of("Pacific/Pago_Pago");      // UTC-11
        ZoneId east = ZoneId.of("Pacific/Kiritimati");     // UTC+14, 25 hours ahead: always a later date
        Dealership inWest = dealerships.save(new Dealership("West", west.getId()));
        Dealership inEast = dealerships.save(new Dealership("East", east.getId()));

        LocalDate stockIn = LocalDate.now(clock.withZone(west)).minusDays(90);
        vehicles.save(new Vehicle(inWest.getId(), "TZW00000000000001", "Toyota", "Corolla", 2024,
                new BigDecimal("25000.00"), stockIn, VehicleStatus.IN_STOCK));
        vehicles.save(new Vehicle(inEast.getId(), "TZE00000000000001", "Toyota", "Corolla", 2024,
                new BigDecimal("25000.00"), stockIn, VehicleStatus.IN_STOCK));

        // West: exactly 90 days old, not aging.
        mockMvc.perform(get("/api/v1/dealerships/" + inWest.getId() + "/vehicles"))
                .andExpect(jsonPath("$.content[0].ageInDays").value(90))
                .andExpect(jsonPath("$.content[0].aging").value(false));
        mockMvc.perform(get("/api/v1/dealerships/" + inWest.getId() + "/vehicles/aging"))
                .andExpect(jsonPath("$.totalElements").value(0));

        // East: the same date is at least 91 days ago, so aging. The database filter agrees with the rule.
        mockMvc.perform(get("/api/v1/dealerships/" + inEast.getId() + "/vehicles"))
                .andExpect(jsonPath("$.content[0].aging").value(true));
        mockMvc.perform(get("/api/v1/dealerships/" + inEast.getId() + "/vehicles/aging"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void scriptTagsInNotesAreStoredAsPlainText() throws Exception {
        Dealership dealership = newDealership();
        Vehicle vehicle = newVehicle(dealership, 120);
        String note = "<script>alert(1)</script>";
        String url = "/api/v1/dealerships/" + dealership.getId() + "/vehicles/" + vehicle.getId() + "/actions";

        mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Name", "manager").header("X-User-Role", "MANAGER")
                        .content("{\"actionType\":\"UNDER_REVIEW\",\"note\":\"" + note + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.note").value(note));

        mockMvc.perform(get(url))
                .andExpect(jsonPath("$[0].note").value(note));
    }

    @Test
    void anUnknownUrlHasTheSameErrorShapeAsEveryOtherError() throws Exception {
        mockMvc.perform(get("/api/v1/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOT_FOUND"));
    }

    @Test
    void aWrongHttpMethodHasAnErrorCode() throws Exception {
        mockMvc.perform(post("/api/v1/dealerships"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
    }
}

