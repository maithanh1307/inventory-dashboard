package com.vehicle.inventory.inventory;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.common.exception.InvalidFilterException;
import com.vehicle.inventory.inventory.dto.VehicleFilterRequest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
class VehicleFilterRequestTest {

    @Test
    void blankMakeAndModelMeanNoFilter() {
        VehicleFilterRequest filter = new VehicleFilterRequest("  ", "", null, null, null);

        assertThat(filter.make()).isNull();
        assertThat(filter.model()).isNull();
    }

    @Test
    void makeAndModelAreTrimmed() {
        VehicleFilterRequest filter = new VehicleFilterRequest("  Toyota ", " Corolla", null, null, null);

        assertThat(filter.make()).isEqualTo("Toyota");
        assertThat(filter.model()).isEqualTo("Corolla");
    }

    @Test
    void minGreaterThanMaxIsRejected() {
        assertThatThrownBy(() -> new VehicleFilterRequest(null, null, 100, 50, null))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("minAgeDays");
    }

    @Test
    void minEqualToMaxIsAllowed() {
        assertThat(new VehicleFilterRequest(null, null, 90, 90, null).minAgeDays()).isEqualTo(90);
    }

    @Test
    void negativeAgesAreRejected() {
        assertThatThrownBy(() -> new VehicleFilterRequest(null, null, -1, null, null))
                .isInstanceOf(InvalidFilterException.class);
        assertThatThrownBy(() -> new VehicleFilterRequest(null, null, null, -1, null))
                .isInstanceOf(InvalidFilterException.class);
    }

    @Test
    void actionTypeTogetherWithNoActionIsContradictory() {
        assertThatThrownBy(() ->
                new VehicleFilterRequest(null, null, null, null, null, ActionType.UNDER_REVIEW, false))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("hasAction");
    }

    @Test
    void actionTypeWithHasActionTrueIsAllowed() {
        VehicleFilterRequest filter =
                new VehicleFilterRequest(null, null, null, null, null, ActionType.UNDER_REVIEW, true);

        assertThat(filter.actionType()).isEqualTo(ActionType.UNDER_REVIEW);
    }
}
