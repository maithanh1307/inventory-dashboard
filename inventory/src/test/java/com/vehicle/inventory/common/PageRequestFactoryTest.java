package com.vehicle.inventory.common;

import com.vehicle.inventory.common.api.PageRequestFactory;
import com.vehicle.inventory.common.config.PaginationProperties;
import com.vehicle.inventory.common.exception.InvalidFilterException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
class PageRequestFactoryTest {

    private final PageRequestFactory factory = new PageRequestFactory(new PaginationProperties(20, 100));

    @Test
    void usesDefaultsWhenNothingIsGiven() {
        Pageable pageable = factory.create(null, null, Sort.unsorted());

        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(20);
    }

    @Test
    void acceptsTheMaximumSize() {
        assertThat(factory.create(2, 100, Sort.unsorted()).getPageSize()).isEqualTo(100);
    }

    @Test
    void rejectsSizeZero() {
        assertThatThrownBy(() -> factory.create(0, 0, Sort.unsorted()))
                .isInstanceOf(InvalidFilterException.class);
    }

    @Test
    void rejectsSizeAboveTheMaximum() {
        assertThatThrownBy(() -> factory.create(0, 101, Sort.unsorted()))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("100");
    }

    @Test
    void rejectsNegativePage() {
        assertThatThrownBy(() -> factory.create(-1, 10, Sort.unsorted()))
                .isInstanceOf(InvalidFilterException.class);
    }
}

