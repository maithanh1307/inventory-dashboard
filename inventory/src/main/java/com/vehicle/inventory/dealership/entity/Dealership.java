package com.vehicle.inventory.dealership.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

@Entity
@Table(name = "dealership")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA only
public class Dealership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 50)
    private String timezone;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt; // UTC

    public Dealership(String name, String timezone) {
        this.name = name;
        this.timezone = timezone;
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public ZoneId zoneId() {
        return ZoneId.of(timezone);
    }
}