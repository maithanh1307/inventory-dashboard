package com.vehicle.inventory.inventory.service;

import com.vehicle.inventory.common.exception.InvalidFilterException;
import org.springframework.data.domain.Sort;

import java.util.Map;
import java.util.Optional;

final class VehicleSorting {

    private static final Map<String, String> FIELDS = Map.of(
            "age", "stockInDate",
            "stockInDate", "stockInDate",
            "price", "price",
            "make", "make",
            "model", "model",
            "modelYear", "modelYear");

    private VehicleSorting() {
    }

    static Sort parse(String sortParam) {
        // Default: oldest vehicles first, which is the same as "age,desc".
        if (sortParam == null || sortParam.isBlank()) {
            return withTieBreaker(Sort.Direction.ASC, "stockInDate");
        }

        String[] parts = sortParam.split(",");
        String field = parts[0].trim();
        String property = FIELDS.get(field);
        if (property == null) {
            throw new InvalidFilterException(
                    "Unsupported sort field '" + field + "'. Allowed: " + String.join(", ", FIELDS.keySet().stream().sorted().toList()));
        }

        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length > 1) {
            Optional<Sort.Direction> parsed = Sort.Direction.fromOptionalString(parts[1].trim());
            direction = parsed.orElseThrow(
                    () -> new InvalidFilterException("Sort direction must be 'asc' or 'desc'"));
        }
        if ("age".equals(field)) {
            direction = direction.isAscending() ? Sort.Direction.DESC : Sort.Direction.ASC;
        }
        return withTieBreaker(direction, property);
    }

    // Without a unique last key, rows with equal values could move between pages.
    private static Sort withTieBreaker(Sort.Direction direction, String property) {
        return Sort.by(direction, property).and(Sort.by(Sort.Direction.ASC, "id"));
    }
}

