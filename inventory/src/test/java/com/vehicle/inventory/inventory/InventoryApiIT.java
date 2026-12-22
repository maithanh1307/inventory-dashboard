package com.vehicle.inventory.inventory;

import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.support.AbstractApiIT;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InventoryApiIT extends AbstractApiIT {

    private String vehiclesUrl(Dealership dealership) {
        return "/api/v1/dealerships/" + dealership.getId() + "/vehicles";
    }

    // ---------- T-13: list, paging, sorting ----------

    @Test
    void listsOnlyInventoryOfTheRequestedDealership() throws Exception {
        Dealership mine = newDealership();
        Dealership other = newDealership();
        newVehicle(mine, 10);
        newVehicle(mine, 100);
        newVehicle(mine, "Honda", "Civic", 50, VehicleStatus.SOLD);   // sold: not inventory
        newVehicle(other, 20);                                         // other dealership

        mockMvc.perform(get(vehiclesUrl(mine)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    @Test
    void reservedAndInTransitVehiclesCountAsInventory() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, "Ford", "Focus", 10, VehicleStatus.RESERVED);
        newVehicle(dealership, "Ford", "Focus", 10, VehicleStatus.IN_TRANSIT);

        mockMvc.perform(get(vehiclesUrl(dealership)))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void defaultOrderIsOldestFirstAndEachRowShowsAgeAndAgingFlag() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, 90);
        newVehicle(dealership, 91);
        newVehicle(dealership, 5);

        mockMvc.perform(get(vehiclesUrl(dealership)))
                .andExpect(jsonPath("$.content[0].ageInDays").value(91))
                .andExpect(jsonPath("$.content[0].aging").value(true))
                .andExpect(jsonPath("$.content[1].ageInDays").value(90))
                .andExpect(jsonPath("$.content[1].aging").value(false))
                .andExpect(jsonPath("$.content[2].ageInDays").value(5))
                .andExpect(jsonPath("$.content[2].aging").value(false));
    }

    @Test
    void emptyDealershipReturnsAnEmptyPage() throws Exception {
        mockMvc.perform(get(vehiclesUrl(newDealership())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void unknownDealershipIsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/dealerships/999999999/vehicles"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOT_FOUND"));
    }

    @Test
    void pagesAreReturnedWithTotals() throws Exception {
        Dealership dealership = newDealership();
        for (int i = 1; i <= 5; i++) {
            newVehicle(dealership, i);
        }

        mockMvc.perform(get(vehiclesUrl(dealership)).param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void pageBeyondTheEndIsEmptyNotAnError() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, 10);

        mockMvc.perform(get(vehiclesUrl(dealership)).param("page", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void sizeZeroAndSizeAboveTheMaximumAreRejected() throws Exception {
        Dealership dealership = newDealership();

        mockMvc.perform(get(vehiclesUrl(dealership)).param("size", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(vehiclesUrl(dealership)).param("size", "10000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILTER"));
    }

    @Test
    void canSortByAModelAscending() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, "Toyota", "Corolla", 10, VehicleStatus.IN_STOCK);
        newVehicle(dealership, "Honda", "Accord", 10, VehicleStatus.IN_STOCK);
        newVehicle(dealership, "Honda", "Civic", 10, VehicleStatus.IN_STOCK);

        mockMvc.perform(get(vehiclesUrl(dealership)).param("sort", "model,asc"))
                .andExpect(jsonPath("$.content[0].model").value("Accord"))
                .andExpect(jsonPath("$.content[1].model").value("Civic"))
                .andExpect(jsonPath("$.content[2].model").value("Corolla"));
    }

    @Test
    void unsupportedSortFieldIsRejected() throws Exception {
        mockMvc.perform(get(vehiclesUrl(newDealership())).param("sort", "vin,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILTER"));
    }

    @Test
    void vehicleWithAFutureStockInDateHasAgeZeroAndIsNotAging() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, -3);

        mockMvc.perform(get(vehiclesUrl(dealership)))
                .andExpect(jsonPath("$.content[0].ageInDays").value(0))
                .andExpect(jsonPath("$.content[0].aging").value(false));
    }

    // ---------- T-14: filters ----------

    @Test
    void makeFilterIgnoresCase() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, "Toyota", "Corolla", 10, VehicleStatus.IN_STOCK);
        newVehicle(dealership, "Honda", "Civic", 10, VehicleStatus.IN_STOCK);

        mockMvc.perform(get(vehiclesUrl(dealership)).param("make", "tOyOtA"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].make").value("Toyota"));
    }

    @Test
    void makeAndModelFiltersAreCombinedWithAnd() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, "Toyota", "Corolla", 10, VehicleStatus.IN_STOCK);
        newVehicle(dealership, "Toyota", "Camry", 10, VehicleStatus.IN_STOCK);
        newVehicle(dealership, "Honda", "Civic", 10, VehicleStatus.IN_STOCK);

        mockMvc.perform(get(vehiclesUrl(dealership)).param("make", "Toyota").param("model", "camry"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].model").value("Camry"));
    }

    @Test
    void unknownMakeReturnsAnEmptyPage() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, 10);

        mockMvc.perform(get(vehiclesUrl(dealership)).param("make", "Ferrari"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void blankMakeIsIgnored() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, 10);

        mockMvc.perform(get(vehiclesUrl(dealership)).param("make", "  "))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void ageRangeFilterIsInclusive() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, 10);
        newVehicle(dealership, 100);
        newVehicle(dealership, 150);
        newVehicle(dealership, 200);

        mockMvc.perform(get(vehiclesUrl(dealership)).param("minAgeDays", "100").param("maxAgeDays", "150"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].ageInDays").value(150))
                .andExpect(jsonPath("$.content[1].ageInDays").value(100));
    }

    @Test
    void agingFilterRespectsTheNinetyDayBoundaryInTheDatabase() throws Exception {
        Dealership dealership = newDealership();
        newVehicle(dealership, 89);
        newVehicle(dealership, 90);
        newVehicle(dealership, 91);
        newVehicle(dealership, 200);

        mockMvc.perform(get(vehiclesUrl(dealership)).param("aging", "true"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].ageInDays").value(200))
                .andExpect(jsonPath("$.content[1].ageInDays").value(91));

        mockMvc.perform(get(vehiclesUrl(dealership)).param("aging", "false"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].ageInDays").value(90))
                .andExpect(jsonPath("$.content[1].ageInDays").value(89));
    }

    @Test
    void minAgeAboveMaxAgeIsRejected() throws Exception {
        mockMvc.perform(get(vehiclesUrl(newDealership())).param("minAgeDays", "100").param("maxAgeDays", "50"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILTER"));
    }

    @Test
    void negativeAndNonNumericAgesAreRejected() throws Exception {
        Dealership dealership = newDealership();

        mockMvc.perform(get(vehiclesUrl(dealership)).param("minAgeDays", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(vehiclesUrl(dealership)).param("minAgeDays", "abc"))
                .andExpect(status().isBadRequest());
    }

    // ---------- dealerships ----------

    @Test
    void dealershipsAreListed() throws Exception {
        newDealership();

        mockMvc.perform(get("/api/v1/dealerships"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Api Test Dealership")));
    }
}

