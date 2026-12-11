package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.InvalidWarehouseException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.LocationCapacityExceededException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.LocationNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.LocationWarehouseLimitExceededException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseStockMismatchException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.Objects;

import static com.fulfilment.application.monolith.helpers.StringHelper.isMissing;

@ApplicationScoped
public class ReplaceWarehouseUseCase implements ReplaceWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final LocationResolver locationResolver;

  public ReplaceWarehouseUseCase(final WarehouseStore warehouseStore, final LocationResolver locationResolver) {
    this.warehouseStore = warehouseStore;
    this.locationResolver = locationResolver;
  }

  @Override
  @Transactional
  public void replace(final Warehouse newWarehouse) {
    if (newWarehouse == null) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_NOT_NULL);
    }

    if (isMissing(newWarehouse.businessUnitCode)) {
      throw new InvalidWarehouseException(ErrorMessage.BUSINESS_CODE_MANDATORY);
    }

    final Warehouse oldWarehouse = warehouseStore.findByBusinessUnitCode(newWarehouse.businessUnitCode)
        .orElseThrow(() -> new WarehouseNotFoundException(newWarehouse.businessUnitCode));

    if (oldWarehouse.isArchived()) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_ALREADY_ARCHIVED);
    }

    validateNewWarehouse(newWarehouse, oldWarehouse);

    if (!Objects.equals(oldWarehouse.stock, newWarehouse.stock)) {
      throw new WarehouseStockMismatchException(oldWarehouse.stock, newWarehouse.stock);
    }

    if (newWarehouse.capacity < oldWarehouse.stock) {
      throw new InvalidWarehouseException(ErrorMessage.NEW_WAREHOUSE_CAPACITY_INSUFFICIENT);
    }

    final Location location = locationResolver.resolveByIdentifier(newWarehouse.location)
        .orElseThrow(() -> new LocationNotFoundException(newWarehouse.location));

    validateLocationLimits(newWarehouse, oldWarehouse, location);

    newWarehouse.businessUnitCode = oldWarehouse.businessUnitCode;
    newWarehouse.createdAt = oldWarehouse.createdAt;
    newWarehouse.archivedAt = null;

    warehouseStore.update(newWarehouse);
  }

  private void validateNewWarehouse(final Warehouse newWarehouse, final Warehouse oldWarehouse) {
    if (isMissing(newWarehouse.location)) {
      throw new InvalidWarehouseException(ErrorMessage.LOCATION_MANDATORY);
    }

    if (newWarehouse.capacity == null || newWarehouse.capacity <= 0) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_CAPACITY_GREATER_ZERO);
    }

    if (newWarehouse.stock == null || newWarehouse.stock < 0) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_STOCK_NOT_NEGATIVE);
    }

    if (newWarehouse.capacity < oldWarehouse.stock) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_INSUFFICIENT_CAPACITY);
    }

    if (newWarehouse.stock > newWarehouse.capacity) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_STOCK_EXCEED_CAPACITY);
    }
  }

  private void validateLocationLimits(final Warehouse newWarehouse, final Warehouse oldWarehouse,
      final Location location) {

    final boolean sameLocation = Objects.equals(oldWarehouse.location, newWarehouse.location);
    final long currentCapacity = warehouseStore.sumActiveCapacityByLocation(location.identification);

    final long capacityAfterReplacement = sameLocation
        ? currentCapacity - oldWarehouse.capacity + newWarehouse.capacity
        : currentCapacity + newWarehouse.capacity;

    if (capacityAfterReplacement > location.maxCapacity) {
      throw new LocationCapacityExceededException(location.identification);
    }

    if (!sameLocation) {
      final long currentWarehouses = warehouseStore.countActiveByLocation(location.identification);
      if (currentWarehouses >= location.maxNumberOfWarehouses) {
        throw new LocationWarehouseLimitExceededException(location.identification);
      }
    }
  }
}
