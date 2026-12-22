package com.vehicle.inventory.common.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.pagination")
public record PaginationProperties(
        @Min(value = 1, message = "app.pagination.default-size must be at least 1")
        @DefaultValue("20") int defaultSize,
        @Min(value = 1, message = "app.pagination.max-size must be at least 1")
        @DefaultValue("100") int maxSize) {

    @AssertTrue(message = "app.pagination.default-size must not exceed app.pagination.max-size")
    public boolean isDefaultSizeWithinMax() {
        return defaultSize <= maxSize;
    }
}
