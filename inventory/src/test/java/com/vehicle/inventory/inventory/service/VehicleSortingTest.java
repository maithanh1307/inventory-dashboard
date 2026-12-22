package com.vehicle.inventory.inventory.service;

import com.vehicle.inventory.common.exception.InvalidFilterException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
class VehicleSortingTest {

    @Test
    void defaultIsOldestVehiclesFirst() {
        Sort sort = VehicleSorting.parse(null);

        assertThat(sort.getOrderFor("stockInDate").getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(sort.getOrderFor("id")).isNotNull();
    }

    @Test
    void blankIsTheSameAsDefault() {
        assertThat(VehicleSorting.parse("  ")).isEqualTo(VehicleSorting.parse(null));
    }

    @Test
    void ageDescendingSortsByEarliestStockInDateFirst() {
        assertThat(VehicleSorting.parse("age,desc").getOrderFor("stockInDate").getDirection())
                .isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void ageAscendingSortsByLatestStockInDateFirst() {
        assertThat(VehicleSorting.parse("age,asc").getOrderFor("stockInDate").getDirection())
                .isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void otherFieldsKeepTheRequestedDirection() {
        assertThat(VehicleSorting.parse("price,desc").getOrderFor("price").getDirection())
                .isEqualTo(Sort.Direction.DESC);
        assertThat(VehicleSorting.parse("model").getOrderFor("model").getDirection())
                .isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void rejectsFieldsOutsideTheWhitelist() {
        assertThatThrownBy(() -> VehicleSorting.parse("vin,asc"))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> VehicleSorting.parse("password"))
                .isInstanceOf(InvalidFilterException.class);
    }

    @Test
    void rejectsUnknownDirection() {
        assertThatThrownBy(() -> VehicleSorting.parse("price,sideways"))
                .isInstanceOf(InvalidFilterException.class);
    }
}
