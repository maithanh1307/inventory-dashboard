package com.vehicle.inventory.actions.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * One entry in a vehicle's action history.
 * Append-only: no setters, and every column is updatable = false.
 */
@Entity
@Table(name = "aging_action")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA only
public class AgingAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Plain id keeps the actions module independent of the inventory module.
    // The database foreign key (fk_aging_action_vehicle) still enforces integrity.
    @Column(name = "vehicle_id", nullable = false, updatable = false)
    private Long vehicleId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "action_type", nullable = false, length = 40, updatable = false)
    private ActionType actionType;

    @Column(length = 500, updatable = false)
    private String note;

    @Column(name = "logged_by", nullable = false, length = 100, updatable = false)
    private String loggedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt; // UTC

    public AgingAction(Long vehicleId, ActionType actionType, String note, String loggedBy) {
        this.vehicleId = vehicleId;
        this.actionType = actionType;
        this.note = note;
        this.loggedBy = loggedBy;
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public AgingAction(Long vehicleId, @NotNull(message = "actionType is required") ActionType actionType, @Size(max = 500, message = "note must be at most 500 characters") String note, @NotBlank(message = "loggedBy is required") @Size(max = 100, message = "loggedBy must be at most 100 characters") String loggedBy, Instant now) {
    }
}