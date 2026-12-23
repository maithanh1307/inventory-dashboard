package com.vehicle.inventory.dealership;

import com.vehicle.inventory.common.exception.ResourceNotFoundException;
import com.vehicle.inventory.dealership.dto.DealershipResponse;
import com.vehicle.inventory.dealership.entity.Dealership;
import com.vehicle.inventory.dealership.repository.DealershipRepository;
import com.vehicle.inventory.dealership.service.DealershipService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DealershipServiceTest {

    @Mock
    private DealershipRepository repository;
    @InjectMocks
    private DealershipService service;

    private Dealership dealership(long id, String name) {
        Dealership dealership = new Dealership(name, "UTC");
        ReflectionTestUtils.setField(dealership, "id", id);
        return dealership;
    }

    @Test
    void findAllMapsEveryDealership() {
        when(repository.findAll()).thenReturn(List.of(dealership(1L, "A"), dealership(2L, "B")));

        List<DealershipResponse> result = service.findAll();

        assertThat(result).extracting(DealershipResponse::name).containsExactly("A", "B");
        assertThat(result).extracting(DealershipResponse::id).containsExactly(1L, 2L);
    }

    @Test
    void getByIdReturnsTheDealership() {
        Dealership dealership = dealership(1L, "A");
        when(repository.findById(1L)).thenReturn(Optional.of(dealership));

        assertThat(service.getById(1L)).isSameAs(dealership);
    }

    @Test
    void getByIdOfAnUnknownDealershipIsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }
}

