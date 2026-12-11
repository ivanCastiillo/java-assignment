package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.InvalidWarehouseException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.LocationNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseStockMismatchException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReplaceWarehouseUseCaseTest {

  @Mock
  private WarehouseStore warehouseStore;

  @Mock
  private LocationResolver locationResolver;

  @InjectMocks
  private ReplaceWarehouseUseCase replaceWarehouseUseCase;

  private Warehouse existingWarehouse;
  private Warehouse replacementWarehouse;

  @BeforeEach
  void setUp() {

    existingWarehouse = new Warehouse();
    existingWarehouse.businessUnitCode = "BU001";
    existingWarehouse.location = "MADRID";
    existingWarehouse.capacity = 100;
    existingWarehouse.stock = 50;
    existingWarehouse.createdAt = LocalDateTime.now().minusDays(10);

    replacementWarehouse = new Warehouse();
    replacementWarehouse.businessUnitCode = "BU001";
    replacementWarehouse.location = "MADRID";
    replacementWarehouse.capacity = 150;
    replacementWarehouse.stock = 50;
  }

  @Test
  void shouldReplaceWarehouseSuccessfully() {

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.of(existingWarehouse));
    when(locationResolver.resolveByIdentifier("MADRID"))
        .thenReturn(Optional.of(new Location("MADRID", 5, 500)));
    when(warehouseStore.sumActiveCapacityByLocation("MADRID")).thenReturn(100L);

    replaceWarehouseUseCase.replace(replacementWarehouse);

    verify(warehouseStore).update(replacementWarehouse);

    assertEquals(50, replacementWarehouse.stock);
    assertEquals(150, replacementWarehouse.capacity);
    assertEquals(existingWarehouse.createdAt, replacementWarehouse.createdAt);
  }

  @Test
  void shouldThrowWhenWarehouseDoesNotExist() {

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.empty());

    assertThrows(WarehouseNotFoundException.class, () -> replaceWarehouseUseCase.replace(replacementWarehouse));

    verify(warehouseStore, never()).update(any());
  }

  @Test
  void shouldThrowWhenStockDoesNotMatch() {

    replacementWarehouse.stock = 60;

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.of(existingWarehouse));

    assertThrows(WarehouseStockMismatchException.class, () -> replaceWarehouseUseCase.replace(replacementWarehouse));

    verify(warehouseStore, never()).update(any());
  }

  @Test
  void shouldThrowWhenNewCapacityIsBelowExistingStock() {

    replacementWarehouse.capacity = 40;

    when(warehouseStore.findByBusinessUnitCode("BU001"))
        .thenReturn(Optional.of(existingWarehouse));

    assertThrows(InvalidWarehouseException.class, () -> replaceWarehouseUseCase.replace(replacementWarehouse));

    verify(warehouseStore, never()).update(any());
  }

  @Test
  void shouldThrowWhenNewLocationDoesNotExist() {

    replacementWarehouse.location = "BARCELONA";

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.of(existingWarehouse));
    when(locationResolver.resolveByIdentifier("BARCELONA")).thenReturn(Optional.empty());

    assertThrows(LocationNotFoundException.class, () -> replaceWarehouseUseCase.replace(replacementWarehouse));

    verify(warehouseStore, never()).update(any());
  }
}
