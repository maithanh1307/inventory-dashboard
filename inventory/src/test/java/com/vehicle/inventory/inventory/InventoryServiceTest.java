package com.vehicle.inventory.inventory;

import com.vehicle.inventory.actions.dto.CurrentActionSummary;
import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.actions.service.AgingActionService;
import com.vehicle.inventory.aging.service.AgingPolicy;
import com.vehicle.inventory.common.api.PageRequestFactory;
import com.vehicle.inventory.common.api.PageResponse;
import com.vehicle.inventory.common.config.AgingProperties;
import com.vehicle.inventory.common.config.PaginationProperties;
import com.vehicle.inventory.common.exception.InvalidFilterException;
import com.vehicle.inventory.common.exception.ResourceNotFoundException;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.service.DealershipService;
import com.vehicle.inventory.inventory.dto.FilterOptionsResponse;
import com.vehicle.inventory.inventory.dto.VehicleDetailResponse;
import com.vehicle.inventory.inventory.dto.VehicleFilterRequest;
import com.vehicle.inventory.inventory.dto.VehicleResponse;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.repository.VehicleRepository;
import com.vehicle.inventory.inventory.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    private static final Long DEALER_ID = 1L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    @Mock
    private DealershipService dealershipService;
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private AgingActionService agingActionService;

    private InventoryService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-21T12:00:00Z"), ZoneOffset.UTC);
        service = new InventoryService(dealershipService, vehicleRepository,
                new AgingPolicy(new AgingProperties(90), clock), agingActionService,
                new PageRequestFactory(new PaginationProperties(20, 100)));
        when(dealershipService.getById(DEALER_ID)).thenReturn(new Dealership("Test", "UTC"));
    }

    private Vehicle vehicle(long id, int ageInDays) {
        Vehicle vehicle = new Vehicle(DEALER_ID, String.format("TST%014d", id), "Toyota", "Corolla", 2024,
                new BigDecimal("25000.00"), TODAY.minusDays(ageInDays), VehicleStatus.IN_STOCK);
        ReflectionTestUtils.setField(vehicle, "id", id);
        return vehicle;
    }

    private static VehicleRepositoryRow row(String make, String model) {
        return new VehicleRepositoryRow(make, model);
    }

    /** Minimal implementation of the repository's projection interface. */
    private record VehicleRepositoryRow(String make, String model) implements VehicleRepository.MakeModelView {
        @Override
        public String getMake() {
            return make;
        }

        @Override
        public String getModel() {
            return model;
        }
    }

    // ---------- list ----------

    @Test
    void listAddsAgeAgingFlagAndCurrentActionToEveryRow() {
        when(vehicleRepository.findAll(ArgumentMatchers.<Specification<Vehicle>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(vehicle(1L, 120), vehicle(2L, 10)), PageRequest.of(0, 20), 2));
        CurrentActionSummary summary = new CurrentActionSummary(
                ActionType.UNDER_REVIEW, "n", "m", Instant.parse("2026-12-01T10:00:00Z"));
        when(agingActionService.findCurrentActions(List.of(1L, 2L))).thenReturn(Map.of(1L, summary));

        PageResponse<VehicleResponse> page = service.list(
                DEALER_ID, new VehicleFilterRequest(null, null, null, null, null), null, null, null);

        assertThat(page.totalElements()).isEqualTo(2);
        assertThat(page.content().get(0).ageInDays()).isEqualTo(120);
        assertThat(page.content().get(0).aging()).isTrue();
        assertThat(page.content().get(0).currentAction()).isSameAs(summary);
        assertThat(page.content().get(1).aging()).isFalse();
        assertThat(page.content().get(1).currentAction()).isNull();
    }

    @Test
    void listRejectsAnOversizedPageBeforeTouchingTheDatabase() {
        assertThatThrownBy(() -> service.list(
                DEALER_ID, new VehicleFilterRequest(null, null, null, null, null), 0, 1000, null))
                .isInstanceOf(InvalidFilterException.class);

        verifyNoInteractions(vehicleRepository);
    }

    // ---------- detail ----------

    @Test
    void detailUsesTheNewestHistoryEntryAsCurrentAction() {
        when(vehicleRepository.findByIdAndDealershipId(10L, DEALER_ID)).thenReturn(Optional.of(vehicle(10L, 120)));
        AgingAction newer = new AgingAction(10L, ActionType.PRICE_REDUCED, "newer", "m");
        AgingAction older = new AgingAction(10L, ActionType.UNDER_REVIEW, "older", "m");
        when(agingActionService.findHistory(10L)).thenReturn(List.of(newer, older));

        VehicleDetailResponse detail = service.getDetail(DEALER_ID, 10L);

        assertThat(detail.vehicle().aging()).isTrue();
        assertThat(detail.vehicle().currentAction().actionType()).isEqualTo(ActionType.PRICE_REDUCED);
        assertThat(detail.actionHistory()).hasSize(2);
    }

    @Test
    void detailOfAVehicleWithoutHistoryHasNoCurrentAction() {
        when(vehicleRepository.findByIdAndDealershipId(10L, DEALER_ID)).thenReturn(Optional.of(vehicle(10L, 5)));
        when(agingActionService.findHistory(10L)).thenReturn(List.of());

        VehicleDetailResponse detail = service.getDetail(DEALER_ID, 10L);

        assertThat(detail.vehicle().currentAction()).isNull();
        assertThat(detail.actionHistory()).isEmpty();
    }

    @Test
    void detailOfAnUnknownVehicleIsNotFound() {
        when(vehicleRepository.findByIdAndDealershipId(10L, DEALER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getDetail(DEALER_ID, 10L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- filter options ----------

    @Test
    void filterOptionsGroupModelsUnderTheirMakeKeepingTheOrder() {
        when(vehicleRepository.findDistinctMakeModels(DEALER_ID, VehicleStatus.INVENTORY)).thenReturn(List.of(
                row("Honda", "Civic"), row("Toyota", "Camry"), row("Toyota", "Corolla")));

        FilterOptionsResponse options = service.getFilterOptions(DEALER_ID);

        assertThat(options.makes()).containsExactly("Honda", "Toyota");
        assertThat(options.modelsByMake().get("Toyota")).containsExactly("Camry", "Corolla");
        assertThat(options.modelsByMake().get("Honda")).containsExactly("Civic");
    }

    @Test
    void filterOptionsOfAnEmptyInventoryAreEmpty() {
        when(vehicleRepository.findDistinctMakeModels(DEALER_ID, VehicleStatus.INVENTORY)).thenReturn(List.of());

        FilterOptionsResponse options = service.getFilterOptions(DEALER_ID);

        assertThat(options.makes()).isEmpty();
        assertThat(options.modelsByMake()).isEmpty();
    }
}
