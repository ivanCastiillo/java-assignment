package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.InvalidWarehouseException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.LocationCapacityExceededException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.LocationNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.LocationWarehouseLimitExceededException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseAlreadyExistsException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateWarehouseUseCaseTest {

  @Mock
  private WarehouseStore warehouseStore;

  @Mock
  private LocationResolver locationResolver;

  @InjectMocks
  private CreateWarehouseUseCase createWarehouseUseCase;

  private Warehouse warehouse;
  private Location location;

  @BeforeEach
  void setUp() {
    warehouse = new Warehouse();
    warehouse.businessUnitCode = "BU001";
    warehouse.location = "MADRID";
    warehouse.capacity = 100;
    warehouse.stock = 50;

    location = new Location("MADRID", 5, 500);
  }

  @Test
  void shouldCreateWarehouseSuccessfully() {

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.empty());
    when(locationResolver.resolveByIdentifier("MADRID")).thenReturn(Optional.of(location));
    when(warehouseStore.countActiveByLocation("MADRID")).thenReturn(0L);
    when(warehouseStore.sumActiveCapacityByLocation("MADRID")).thenReturn(0L);

    createWarehouseUseCase.create(warehouse);

    final ArgumentCaptor<Warehouse> captor = ArgumentCaptor.forClass(Warehouse.class);

    verify(warehouseStore).create(captor.capture());

    final Warehouse savedWarehouse = captor.getValue();

    assertEquals("BU001", savedWarehouse.businessUnitCode);
    assertEquals("MADRID", savedWarehouse.location);
    assertEquals(100, savedWarehouse.capacity);
    assertEquals(50, savedWarehouse.stock);
    assertNotNull(savedWarehouse.createdAt);
    assertNull(savedWarehouse.archivedAt);
  }

  @Test
  void shouldThrowExceptionWhenBusinessUnitCodeAlreadyExists() {

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.of(warehouse));

    assertThrows(WarehouseAlreadyExistsException.class, () -> createWarehouseUseCase.create(warehouse));

    verify(warehouseStore, never()).create(any());
  }

  @Test
  void shouldThrowExceptionWhenLocationDoesNotExist() {

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.empty());
    when(locationResolver.resolveByIdentifier("MADRID")).thenReturn(Optional.empty());

    assertThrows(LocationNotFoundException.class, () -> createWarehouseUseCase.create(warehouse));

    verify(warehouseStore, never()).create(any());
  }

  @Test
  void shouldThrowExceptionWhenWarehouseCapacityIsInvalid() {

    warehouse.capacity = -10;

    assertThrows(InvalidWarehouseException.class, () -> createWarehouseUseCase.create(warehouse));

    verify(warehouseStore, never()).create(any());
  }

  @Test
  void shouldThrowExceptionWhenStockExceedsWarehouseCapacity() {

    warehouse.stock = 150;

    assertThrows(InvalidWarehouseException.class, () -> createWarehouseUseCase.create(warehouse));

    verify(warehouseStore, never()).create(any());
  }

  @Test
  void shouldThrowExceptionWhenLocationCapacityIsExceeded() {

    final Location limitedLocation = new Location("MADRID", 5, 150);

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.empty());
    when(locationResolver.resolveByIdentifier("MADRID")).thenReturn(Optional.of(limitedLocation));
    when(warehouseStore.sumActiveCapacityByLocation("MADRID")).thenReturn(100L);

    warehouse.capacity = 100;

    assertThrows(LocationCapacityExceededException.class, () -> createWarehouseUseCase.create(warehouse));

    verify(warehouseStore, never()).create(any());
  }

  @Test
  void shouldThrowExceptionWhenLocationWarehouseLimitIsExceeded() {

    final Location limitedLocation = new Location("MADRID", 2, 500);

    when(warehouseStore.findByBusinessUnitCode("BU001")).thenReturn(Optional.empty());
    when(locationResolver.resolveByIdentifier("MADRID")).thenReturn(Optional.of(limitedLocation));
    when(warehouseStore.countActiveByLocation("MADRID")).thenReturn(2L);

    assertThrows(LocationWarehouseLimitExceededException.class, () -> createWarehouseUseCase.create(warehouse));

    verify(warehouseStore, never()).create(any());
  }
}
