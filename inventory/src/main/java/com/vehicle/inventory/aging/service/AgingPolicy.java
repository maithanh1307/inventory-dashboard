package com.vehicle.inventory.aging.service;

import com.vehicle.inventory.aging.dto.AgingInfo;
import com.vehicle.inventory.common.config.AgingProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Component
@RequiredArgsConstructor
public class AgingPolicy {

    private final AgingProperties properties;
    private final Clock clock;

    /** Today's date at the dealership. */
    public LocalDate today(ZoneId dealershipZone) {
        return LocalDate.now(clock.withZone(dealershipZone));
    }

    public AgingInfo evaluate(LocalDate stockInDate, ZoneId dealershipZone) {
        return evaluate(stockInDate, today(dealershipZone));
    }

    public AgingInfo evaluate(LocalDate stockInDate, LocalDate today) {
        long days = ChronoUnit.DAYS.between(stockInDate, today);
        // A stock-in date in the future is bad data (EC-10): show age 0, never aging.
        int ageInDays = (int) Math.max(0, days);
        return new AgingInfo(ageInDays, days > properties.thresholdDays());
    }

    /**
     * The same rule expressed as a date, so the database can apply it:
     * a vehicle is aging exactly when its stock-in date is BEFORE this date.
     */
    public LocalDate agingCutoff(LocalDate today) {
        return today.minusDays(properties.thresholdDays());
    }
}

