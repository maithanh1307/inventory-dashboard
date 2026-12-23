package com.vehicle.inventory.inventory.entity;

import aj.org.objectweb.asm.commons.Remapper;

import java.util.EnumSet;
import java.util.Set;

public enum VehicleStatus {

    IN_STOCK,
    RESERVED,
    IN_TRANSIT,
    SOLD;

    public static final Set<VehicleStatus> INVENTORY =
            EnumSet.of(
                    IN_STOCK,
                    RESERVED,
                    IN_TRANSIT
            );
}
