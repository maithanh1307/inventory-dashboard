package com.vehicle.inventory.common.security;

import java.util.Optional;

public enum Role {
    MANAGER,
    VIEWER;

    /** Case-insensitive. Unknown text gives an empty result (treated as "no permission"). */
    public static Optional<Role> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        for (Role role : values()) {
            if (role.name().equalsIgnoreCase(text.trim())) {
                return Optional.of(role);
            }
        }
        return Optional.empty();
    }
}
