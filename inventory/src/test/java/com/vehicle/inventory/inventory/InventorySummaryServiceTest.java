package com.vehicle.inventory.inventory;

import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.repository.AgingActionRepository;
import com.vehicle.inventory.aging.service.AgingPolicy;
import com.vehicle.inventory.common.config.AgingProperties;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.service.DealershipService;
import com.vehicle.inventory.inventory.dto.InventorySummaryResponse;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.repository.VehicleRepository;
import com.vehicle.inventory.inventory.service.InventorySummaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventorySummaryServiceTest {

    private static final Long DEALER_ID = 1L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    @Mock
    private DealershipService dealershipService;
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private AgingActionRepository actionRepository;

    private InventorySummaryService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-21T12:00:00Z"), ZoneOffset.UTC);
        service = new InventorySummaryService(dealershipService, vehicleRepository, actionRepository,
                new AgingPolicy(new AgingProperties(90), clock));
        when(dealershipService.getById(DEALER_ID)).thenReturn(new Dealership("Test", "UTC"));
    }

    private static AgingActionRepository.ActionCountView view(ActionType type, long count) {
        return new AgingActionRepository.ActionCountView() {
            @Override
            public ActionType getActionType() {
                return type;
            }

            @Override
            public Long getVehicleCount() {
                return count;
            }
        };
    }

    /** The service counts twice: first all inventory, then aging inventory. */
    private void givenCounts(long total, long aging) {
        when(vehicleRepository.count(ArgumentMatchers.<Specification<Vehicle>>any())).thenReturn(total, aging);
    }

    private void givenAverageAge(Double average) {
        when(vehicleRepository.averageAgeInDays(eq(DEALER_ID), anyCollection(), eq(TODAY))).thenReturn(average);
    }

    private void givenActionCounts(List<AgingActionRepository.ActionCountView> rows) {
        when(actionRepository.countAgingVehiclesByCurrentAction(
                eq(DEALER_ID), eq(VehicleStatus.INVENTORY), eq(TODAY.minusDays(90)))).thenReturn(rows);
    }

    @Test
    void combinesTheCountsIntoTheKpis() {
        givenCounts(10, 4);
        givenAverageAge(42.349);
        givenActionCounts(List.of(view(ActionType.UNDER_REVIEW, 2), view(ActionType.PRICE_REDUCED, 1)));

        InventorySummaryResponse summary = service.summarize(DEALER_ID);

        assertThat(summary.totalVehicles()).isEqualTo(10);
        assertThat(summary.agingVehicles()).isEqualTo(4);
        assertThat(summary.agingPercentage()).isEqualTo(40.0);
        assertThat(summary.averageAgeDays()).isEqualTo(42.3);
        assertThat(summary.agingWithoutAction()).isEqualTo(1);   // 4 aging - 3 with an action
        assertThat(summary.agingByCurrentAction())
                .containsEntry(ActionType.UNDER_REVIEW, 2L)
                .containsEntry(ActionType.PRICE_REDUCED, 1L)
                .containsEntry(ActionType.PROMOTION_PLANNED, 0L)
                .hasSize(ActionType.values().length);   // every type is present, even with 0
    }

    @Test
    void emptyInventoryGivesZerosNotNaN() {
        givenCounts(0, 0);
        givenAverageAge(null);                       // AVG of no rows is NULL
        givenActionCounts(List.of());

        InventorySummaryResponse summary = service.summarize(DEALER_ID);

        assertThat(summary.totalVehicles()).isZero();
        assertThat(summary.agingPercentage()).isZero();
        assertThat(summary.averageAgeDays()).isZero();
        assertThat(summary.agingWithoutAction()).isZero();
    }

    @Test
    void percentageAndAverageAreRoundedToOneDecimal() {
        givenCounts(3, 1);
        givenAverageAge(10.04);
        givenActionCounts(List.of());

        InventorySummaryResponse summary = service.summarize(DEALER_ID);

        assertThat(summary.agingPercentage()).isEqualTo(33.3);
        assertThat(summary.averageAgeDays()).isEqualTo(10.0);
    }

    @Test
    void agingWithoutActionNeverGoesNegative() {
        // can only happen if a vehicle ages out between two queries; the KPI must not show -2
        givenCounts(5, 1);
        givenAverageAge(50.0);
        givenActionCounts(List.of(view(ActionType.UNDER_REVIEW, 3)));

        assertThat(service.summarize(DEALER_ID).agingWithoutAction()).isZero();
    }
}

