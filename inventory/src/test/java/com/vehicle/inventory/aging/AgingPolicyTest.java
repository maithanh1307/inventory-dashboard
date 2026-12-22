package com.vehicle.inventory.aging;

import com.vehicle.inventory.aging.dto.AgingInfo;
import com.vehicle.inventory.aging.service.AgingPolicy;
import com.vehicle.inventory.common.config.AgingProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.*;

import static org.assertj.core.api.Assertions.assertThat;

class AgingPolicyTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-21T12:00:00Z"), ZoneOffset.UTC);
    private final AgingPolicy policy = new AgingPolicy(new AgingProperties(90), clock);

    @ParameterizedTest(name = "{0} days old -> aging = {1}")
    @CsvSource({"0,false", "1,false", "89,false", "90,false", "91,true", "400,true"})
    void agingMeansStrictlyMoreThanNinetyDays(int age, boolean expectedAging) {
        AgingInfo info = policy.evaluate(TODAY.minusDays(age), ZoneOffset.UTC);

        assertThat(info.ageInDays()).isEqualTo(age);
        assertThat(info.aging()).isEqualTo(expectedAging);
    }

    @Test
    void thresholdIsConfigurable() {
        AgingPolicy thirtyDays = new AgingPolicy(new AgingProperties(30), clock);

        assertThat(thirtyDays.evaluate(TODAY.minusDays(30), ZoneOffset.UTC).aging()).isFalse();
        assertThat(thirtyDays.evaluate(TODAY.minusDays(31), ZoneOffset.UTC).aging()).isTrue();
    }

    @Test
    void futureStockInDateHasAgeZeroAndIsNeverAging() {
        AgingInfo info = policy.evaluate(TODAY.plusDays(5), ZoneOffset.UTC);

        assertThat(info.ageInDays()).isZero();
        assertThat(info.aging()).isFalse();
    }

    @Test
    void todayDependsOnTheDealershipTimeZone() {
        // 20:00 UTC on 20 Dec is already 21 Dec in Vietnam (UTC+7).
        Clock lateEvening = Clock.fixed(Instant.parse("2026-12-20T20:00:00Z"), ZoneOffset.UTC);
        AgingPolicy latePolicy = new AgingPolicy(new AgingProperties(90), lateEvening);
        LocalDate stockIn = LocalDate.of(2026, 9, 21);

        AgingInfo inLondon = latePolicy.evaluate(stockIn, ZoneId.of("Europe/London"));
        AgingInfo inVietnam = latePolicy.evaluate(stockIn, ZoneId.of("Asia/Ho_Chi_Minh"));

        assertThat(inLondon.ageInDays()).isEqualTo(90);
        assertThat(inLondon.aging()).isFalse();
        assertThat(inVietnam.ageInDays()).isEqualTo(91);
        assertThat(inVietnam.aging()).isTrue();
    }

    /** Guards the database filter (date before cutoff) against drifting from the in-memory rule. */
    @Test
    void cutoffDateGivesTheSameAnswerAsTheRule() {
        LocalDate cutoff = policy.agingCutoff(TODAY);

        for (int age = 0; age <= 200; age++) {
            LocalDate stockIn = TODAY.minusDays(age);
            assertThat(stockIn.isBefore(cutoff))
                    .as("age %d", age)
                    .isEqualTo(policy.evaluate(stockIn, TODAY).aging());
        }
    }
}
