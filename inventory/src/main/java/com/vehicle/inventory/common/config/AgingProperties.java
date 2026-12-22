package com.vehicle.inventory.common.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.aging")
public record AgingProperties(@Min(value = 1, message = "app.aging.threshold-days must be at least 1")
                            @DefaultValue("90") int thresholdDays) {
}
