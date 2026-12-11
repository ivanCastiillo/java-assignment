package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.InvalidWarehouseException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArchiveWarehouseUseCaseTest {

  @Mock
  private WarehouseStore warehouseStore;

  @InjectMocks
  private ArchiveWarehouseUseCase archiveWarehouseUseCase;

  private Warehouse warehouse;

  @BeforeEach
  void setUp() {
    warehouse = new Warehouse();
    warehouse.businessUnitCode = "BU001";
    warehouse.location = "MADRID";
    warehouse.capacity = 100;
    warehouse.stock = 50;
  }

  @Test
  void shouldArchiveWarehouseSuccessfully() {

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.of(warehouse));

    archiveWarehouseUseCase.archive(warehouse);

    assertNotNull(warehouse.archivedAt);

    verify(warehouseStore).update(warehouse);
  }

  @Test
  void shouldThrowWhenWarehouseDoesNotExist() {

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.empty());

    assertThrows(WarehouseNotFoundException.class, () -> archiveWarehouseUseCase.archive(warehouse));

    verify(warehouseStore, never()).update(any());
  }

  @Test
  void shouldThrowWhenWarehouseIsAlreadyArchived() {

    warehouse.archivedAt = LocalDateTime.now().minusDays(1);

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.of(warehouse));

    assertThrows(InvalidWarehouseException.class, () -> archiveWarehouseUseCase.archive(warehouse));

    verify(warehouseStore, never()).update(any());
  }
}
