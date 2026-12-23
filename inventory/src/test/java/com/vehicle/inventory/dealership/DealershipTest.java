package com.vehicle.inventory.dealership;

import com.vehicle.inventory.dealership.entity.Dealership;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
class DealershipTest {

    @Test
    void zoneIdIsReadFromTheTimezoneColumn() {
        Dealership dealership = new Dealership("Test", "Asia/Ho_Chi_Minh");

        assertThat(dealership.zoneId()).isEqualTo(ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    @Test
    void constructorFillsEveryField() {
        Dealership dealership = new Dealership("Downtown", "UTC");

        assertThat(dealership.getName()).isEqualTo("Downtown");
        assertThat(dealership.getTimezone()).isEqualTo("UTC");
        assertThat(dealership.getCreatedAt()).isNotNull();
    }
}
