package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.InvalidWarehouseException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.LocationCapacityExceededException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.LocationNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.LocationWarehouseLimitExceededException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseAlreadyExistsException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;

import static com.fulfilment.application.monolith.helpers.StringHelper.isMissing;

@ApplicationScoped
public class CreateWarehouseUseCase implements CreateWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final LocationResolver locationResolver;

  public CreateWarehouseUseCase(final WarehouseStore warehouseStore, final LocationResolver locationResolver) {
    this.warehouseStore = warehouseStore;
    this.locationResolver = locationResolver;
  }

  @Override
  @Transactional
  public void create(final Warehouse warehouse) {
    validateWarehouse(warehouse);

    if (warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode).isPresent()) {
      throw new WarehouseAlreadyExistsException(warehouse.businessUnitCode);
    }

    final Location location = locationResolver.resolveByIdentifier(warehouse.location)
        .orElseThrow(() -> new LocationNotFoundException(warehouse.location));

    validateLocationCapacity(warehouse, location);
    validateLocationWarehouseLimit(location);

    warehouse.createdAt = LocalDateTime.now();
    warehouse.archivedAt = null;

    warehouseStore.create(warehouse);
  }

  private void validateWarehouse(final Warehouse warehouse) {
    if (warehouse == null) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_NOT_NULL);
    }

    if (isMissing(warehouse.businessUnitCode)) {
      throw new InvalidWarehouseException(ErrorMessage.BUSINESS_CODE_MANDATORY);
    }

    if (isMissing(warehouse.location)) {
      throw new InvalidWarehouseException(ErrorMessage.LOCATION_MANDATORY);
    }

    if (warehouse.capacity == null || warehouse.capacity <= 0) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_CAPACITY_GREATER_ZERO);
    }

    if (warehouse.stock == null || warehouse.stock < 0) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_STOCK_NOT_NEGATIVE);
    }

    if (warehouse.stock > warehouse.capacity) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_STOCK_EXCEED_CAPACITY);
    }
  }

  private void validateLocationCapacity(final Warehouse warehouse, final Location location) {
    final long currentCapacity = warehouseStore.sumActiveCapacityByLocation(location.identification);
    final long totalCapacity = currentCapacity + warehouse.capacity;

    if (totalCapacity > location.maxCapacity) {
      throw new LocationCapacityExceededException(location.identification);
    }
  }

  private void validateLocationWarehouseLimit(final Location location) {
    final long currentWarehouses = warehouseStore.countActiveByLocation(location.identification);

    if (currentWarehouses >= location.maxNumberOfWarehouses) {
      throw new LocationWarehouseLimitExceededException(location.identification);
    }
  }
}
