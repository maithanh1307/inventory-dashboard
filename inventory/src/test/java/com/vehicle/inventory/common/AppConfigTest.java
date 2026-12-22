package com.vehicle.inventory.common;

import com.vehicle.inventory.common.config.AgingProperties;
import com.vehicle.inventory.common.config.AppConfig;
import com.vehicle.inventory.common.config.PaginationProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Clock;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class AppConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(AppConfig.class);

    @Test
    void agingThresholdDefaultsTo90() {
        runner.run(context -> assertThat(context.getBean(AgingProperties.class).thresholdDays()).isEqualTo(90));
    }

    @Test
    void agingThresholdCanBeConfigured() {
        runner.withPropertyValues("app.aging.threshold-days=120")
                .run(context -> assertThat(context.getBean(AgingProperties.class).thresholdDays()).isEqualTo(120));
    }

    @Test
    void zeroThresholdStopsStartup() {
        runner.withPropertyValues("app.aging.threshold-days=0")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void negativeThresholdStopsStartup() {
        runner.withPropertyValues("app.aging.threshold-days=-5")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void paginationDefaultsAre20And100() {
        runner.run(context -> {
            PaginationProperties pagination = context.getBean(PaginationProperties.class);
            assertThat(pagination.defaultSize()).isEqualTo(20);
            assertThat(pagination.maxSize()).isEqualTo(100);
        });
    }

    @Test
    void defaultPageSizeAboveMaximumStopsStartup() {
        runner.withPropertyValues("app.pagination.default-size=200", "app.pagination.max-size=100")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void clockIsInUtc() {
        runner.run(context -> assertThat(context.getBean(Clock.class).getZone()).isEqualTo(ZoneOffset.UTC));
    }
}