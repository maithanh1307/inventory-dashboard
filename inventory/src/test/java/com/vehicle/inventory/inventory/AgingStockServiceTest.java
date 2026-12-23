package com.vehicle.inventory.inventory;

import com.vehicle.inventory.aging.service.AgingStockService;
import com.vehicle.inventory.inventory.dto.VehicleFilterRequest;
import com.vehicle.inventory.inventory.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AgingStockServiceTest {

    @Mock
    private InventoryService inventoryService;
    @InjectMocks
    private AgingStockService service;

    @Test
    void agingViewIsTheInventoryQueryWithTheAgingFilterAndTheDefaultSort() {
        service.listAging(1L, "honda", "civic", 2, 15);

        ArgumentCaptor<VehicleFilterRequest> filter = ArgumentCaptor.forClass(VehicleFilterRequest.class);
        verify(inventoryService).list(eq(1L), filter.capture(), eq(2), eq(15), isNull());
        assertThat(filter.getValue().aging()).isTrue();
        assertThat(filter.getValue().make()).isEqualTo("honda");
        assertThat(filter.getValue().model()).isEqualTo("civic");
        assertThat(filter.getValue().minAgeDays()).isNull();
    }
}

