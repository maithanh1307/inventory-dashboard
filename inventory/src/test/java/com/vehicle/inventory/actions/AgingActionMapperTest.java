package com.vehicle.inventory.actions;

import com.vehicle.inventory.actions.dto.ActionResponse;
import com.vehicle.inventory.actions.dto.CurrentActionSummary;
import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.actions.mapper.AgingActionMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AgingActionMapperTest {

    private AgingAction action() {
        AgingAction action = new AgingAction(5L, ActionType.PRICE_REDUCTION_PLANNED, "cut 8%", "manager");
        ReflectionTestUtils.setField(action, "id", 9L);
        ReflectionTestUtils.setField(action, "createdAt", LocalDateTime.of(2026, 12, 1, 10, 0));
        return action;
    }

    @Test
    void mapsActionToResponseWithUtcInstant() {
        ActionResponse response = AgingActionMapper.toResponse(action());

        assertThat(response.id()).isEqualTo(9L);
        assertThat(response.vehicleId()).isEqualTo(5L);
        assertThat(response.actionType()).isEqualTo(ActionType.PRICE_REDUCTION_PLANNED);
        assertThat(response.note()).isEqualTo("cut 8%");
        assertThat(response.loggedBy()).isEqualTo("manager");
        assertThat(response.createdAt()).isEqualTo(Instant.parse("2026-12-01T10:00:00Z"));
    }

    @Test
    void mapsActionToSummary() {
        CurrentActionSummary summary = AgingActionMapper.toSummary(action());

        assertThat(summary.actionType()).isEqualTo(ActionType.PRICE_REDUCTION_PLANNED);
        assertThat(summary.loggedAt()).isEqualTo(Instant.parse("2026-12-01T10:00:00Z"));
    }

    @Test
    void summaryOfNoActionIsNull() {
        assertThat(AgingActionMapper.toSummary(null)).isNull();
    }
}

