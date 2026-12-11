package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.InvalidWarehouseException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;

import static com.fulfilment.application.monolith.helpers.StringHelper.isMissing;

@ApplicationScoped
public class ArchiveWarehouseUseCase implements ArchiveWarehouseOperation {

  private final WarehouseStore warehouseStore;

  public ArchiveWarehouseUseCase(WarehouseStore warehouseStore) {
    this.warehouseStore = warehouseStore;
  }

  @Override
  @Transactional
  public void archive(final Warehouse warehouse) {
    if (warehouse == null) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_NOT_NULL);
    }

    if (isMissing(warehouse.businessUnitCode)) {
      throw new InvalidWarehouseException(ErrorMessage.BUSINESS_CODE_MANDATORY);
    }

    final Warehouse existingWarehouse = warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode)
        .orElseThrow(() -> new WarehouseNotFoundException(warehouse.businessUnitCode));

    if (existingWarehouse.isArchived()) {
      throw new InvalidWarehouseException(ErrorMessage.WAREHOUSE_ALREADY_ARCHIVED);
    }

    existingWarehouse.archivedAt = LocalDateTime.now();

    warehouseStore.update(existingWarehouse);
  }
}
