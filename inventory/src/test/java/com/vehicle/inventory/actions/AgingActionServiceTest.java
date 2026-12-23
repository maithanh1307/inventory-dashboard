package com.vehicle.inventory.actions;

import com.vehicle.inventory.actions.dto.ActionResponse;
import com.vehicle.inventory.actions.dto.CurrentActionSummary;
import com.vehicle.inventory.actions.dto.LogActionRequest;
import com.vehicle.inventory.actions.entity.ActionType;
import com.vehicle.inventory.actions.entity.AgingAction;
import com.vehicle.inventory.actions.repository.AgingActionRepository;
import com.vehicle.inventory.actions.service.AgingActionService;
import com.vehicle.inventory.aging.service.AgingPolicy;
import com.vehicle.inventory.common.config.AgingProperties;
import com.vehicle.inventory.common.exception.BusinessRuleViolationException;
import com.vehicle.inventory.common.exception.ConflictException;
import com.vehicle.inventory.common.exception.ResourceNotFoundException;
import com.vehicle.inventory.common.metrics.InventoryMetrics;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.service.DealershipService;
import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;
import com.vehicle.inventory.inventory.repository.VehicleRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgingActionServiceTest {

    private static final Long DEALER_ID = 1L;
    private static final Long VEHICLE_ID = 10L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    @Mock
    private DealershipService dealershipService;
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private AgingActionRepository actionRepository;

    private final MeterRegistry registry = new SimpleMeterRegistry();
    private AgingActionService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-21T12:00:00Z"), ZoneOffset.UTC);
        AgingPolicy policy = new AgingPolicy(new AgingProperties(90), clock);
        InventoryMetrics metrics = new InventoryMetrics(registry, vehicleRepository, policy, clock);
        service = new AgingActionService(dealershipService, vehicleRepository, actionRepository, policy, metrics);
    }

    private Vehicle vehicle(int ageInDays, VehicleStatus status) {
        Vehicle vehicle = new Vehicle(DEALER_ID, "TST00000000000001", "Toyota", "Corolla", 2024,
                new BigDecimal("25000.00"), TODAY.minusDays(ageInDays), status);
        ReflectionTestUtils.setField(vehicle, "id", VEHICLE_ID);
        return vehicle;
    }

    private void givenDealership() {
        when(dealershipService.getById(DEALER_ID)).thenReturn(new Dealership("Test", "UTC"));
    }

    /** logAction uses the lookup with the optimistic lock. */
    private void givenVehicleForLogging(Vehicle vehicle) {
        when(vehicleRepository.findForActionByIdAndDealershipId(VEHICLE_ID, DEALER_ID)).thenReturn(Optional.of(vehicle));
    }

    /** The history endpoints use the plain lookup. */
    private void givenVehicleForReading(Vehicle vehicle) {
        when(vehicleRepository.findByIdAndDealershipId(VEHICLE_ID, DEALER_ID)).thenReturn(Optional.of(vehicle));
    }

    private LogActionRequest request(String note) {
        return new LogActionRequest(ActionType.PRICE_REDUCTION_PLANNED, note);
    }

    private double loggedCount(ActionType type) {
        return registry.get("inventory.actions.logged").tag("actionType", type.name()).counter().count();
    }

    // ---------- logAction ----------

    @Test
    void logsAnActionForAnAgingVehicleAndRecordsWhoLoggedIt() {
        givenDealership();
        givenVehicleForLogging(vehicle(91, VehicleStatus.IN_STOCK));
        when(actionRepository.save(any(AgingAction.class))).thenAnswer(call -> call.getArgument(0));

        ActionResponse response = service.logAction(DEALER_ID, VEHICLE_ID, request("cut 8%"), "alice");

        assertThat(response.vehicleId()).isEqualTo(VEHICLE_ID);
        assertThat(response.actionType()).isEqualTo(ActionType.PRICE_REDUCTION_PLANNED);
        assertThat(response.note()).isEqualTo("cut 8%");
        assertThat(response.loggedBy()).isEqualTo("alice");
        verify(actionRepository).save(any(AgingAction.class));
    }

    @Test
    void aSuccessfullyLoggedActionIsCounted() {
        givenDealership();
        givenVehicleForLogging(vehicle(120, VehicleStatus.IN_STOCK));
        when(actionRepository.save(any(AgingAction.class))).thenAnswer(call -> call.getArgument(0));

        service.logAction(DEALER_ID, VEHICLE_ID, request(null), "alice");

        assertThat(loggedCount(ActionType.PRICE_REDUCTION_PLANNED)).isEqualTo(1.0);
    }

    @Test
    void aRejectedActionIsNotCounted() {
        givenDealership();
        givenVehicleForLogging(vehicle(5, VehicleStatus.IN_STOCK));

        assertThatThrownBy(() -> service.logAction(DEALER_ID, VEHICLE_ID, request(null), "alice"))
                .isInstanceOf(BusinessRuleViolationException.class);

        assertThat(registry.find("inventory.actions.logged").counter()).isNull();
    }

    @Test
    void rejectsAVehicleThatIsExactlyNinetyDaysOld() {
        givenDealership();
        givenVehicleForLogging(vehicle(90, VehicleStatus.IN_STOCK));

        assertThatThrownBy(() -> service.logAction(DEALER_ID, VEHICLE_ID, request(null), "alice"))
                .isInstanceOf(BusinessRuleViolationException.class);
        verify(actionRepository, never()).save(any());
    }

    @Test
    void rejectsAFreshVehicle() {
        givenDealership();
        givenVehicleForLogging(vehicle(5, VehicleStatus.IN_STOCK));

        assertThatThrownBy(() -> service.logAction(DEALER_ID, VEHICLE_ID, request(null), "alice"))
                .isInstanceOf(BusinessRuleViolationException.class);
        verify(actionRepository, never()).save(any());
    }

    @Test
    void rejectsASoldVehicleEvenWhenItIsOld() {
        givenDealership();
        givenVehicleForLogging(vehicle(300, VehicleStatus.SOLD));

        assertThatThrownBy(() -> service.logAction(DEALER_ID, VEHICLE_ID, request(null), "alice"))
                .isInstanceOf(ConflictException.class);
        verify(actionRepository, never()).save(any());
    }

    @Test
    void unknownVehicleOrVehicleOfAnotherDealershipIsNotFound() {
        givenDealership();
        when(vehicleRepository.findForActionByIdAndDealershipId(VEHICLE_ID, DEALER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.logAction(DEALER_ID, VEHICLE_ID, request(null), "alice"))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(actionRepository, never()).save(any());
    }

    @Test
    void unknownDealershipIsNotFoundAndNothingElseIsTouched() {
        when(dealershipService.getById(DEALER_ID)).thenThrow(new ResourceNotFoundException("Dealership 1 not found"));

        assertThatThrownBy(() -> service.logAction(DEALER_ID, VEHICLE_ID, request(null), "alice"))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(vehicleRepository, actionRepository);
    }

    @Test
    void blankNoteIsStoredAsNull() {
        givenDealership();
        givenVehicleForLogging(vehicle(120, VehicleStatus.IN_STOCK));
        when(actionRepository.save(any(AgingAction.class))).thenAnswer(call -> call.getArgument(0));

        service.logAction(DEALER_ID, VEHICLE_ID, request("   "), "alice");

        ArgumentCaptor<AgingAction> saved = ArgumentCaptor.forClass(AgingAction.class);
        verify(actionRepository).save(saved.capture());
        assertThat(saved.getValue().getNote()).isNull();
    }

    // ---------- history ----------

    @Test
    void historyIsReturnedInTheOrderTheRepositoryGivesIt() {
        givenDealership();
        givenVehicleForReading(vehicle(120, VehicleStatus.IN_STOCK));
        AgingAction newer = new AgingAction(VEHICLE_ID, ActionType.PRICE_REDUCED, "newer", "manager");
        AgingAction older = new AgingAction(VEHICLE_ID, ActionType.UNDER_REVIEW, "older", "manager");
        when(actionRepository.findByVehicleIdOrderByCreatedAtDescIdDesc(VEHICLE_ID))
                .thenReturn(List.of(newer, older));

        List<ActionResponse> history = service.getHistory(DEALER_ID, VEHICLE_ID);

        assertThat(history).extracting(ActionResponse::note).containsExactly("newer", "older");
    }

    @Test
    void historyOfAnUnknownVehicleIsNotFound() {
        givenDealership();
        when(vehicleRepository.findByIdAndDealershipId(VEHICLE_ID, DEALER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getHistory(DEALER_ID, VEHICLE_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- current actions (batch) ----------

    @Test
    void noVehiclesMeansNoQuery() {
        assertThat(service.findCurrentActions(List.of())).isEmpty();
        verifyNoInteractions(actionRepository);
    }

    @Test
    void currentActionIsTheFirstRowPerVehicle() {
        AgingAction v1Newest = new AgingAction(1L, ActionType.PRICE_REDUCED, "v1 newest", "m");
        AgingAction v1Older = new AgingAction(1L, ActionType.UNDER_REVIEW, "v1 older", "m");
        AgingAction v2Only = new AgingAction(2L, ActionType.PROMOTION_PLANNED, "v2", "m");
        when(actionRepository.findByVehicleIdInOrderByVehicleIdAscCreatedAtDescIdDesc(List.of(1L, 2L, 3L)))
                .thenReturn(List.of(v1Newest, v1Older, v2Only));

        Map<Long, CurrentActionSummary> current = service.findCurrentActions(List.of(1L, 2L, 3L));

        assertThat(current.get(1L).actionType()).isEqualTo(ActionType.PRICE_REDUCED);
        assertThat(current.get(2L).actionType()).isEqualTo(ActionType.PROMOTION_PLANNED);
        assertThat(current).doesNotContainKey(3L);
    }
}

