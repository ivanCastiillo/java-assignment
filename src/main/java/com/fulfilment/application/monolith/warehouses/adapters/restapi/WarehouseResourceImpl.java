package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import com.warehouse.api.WarehouseResource;
import com.warehouse.api.beans.Warehouse;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@RequestScoped
public class WarehouseResourceImpl implements WarehouseResource {

  private final CreateWarehouseOperation createWarehouseOperation;
  private final ReplaceWarehouseOperation replaceWarehouseOperation;
  private final ArchiveWarehouseOperation archiveWarehouseOperation;
  private final WarehouseStore warehouseStore;

  public WarehouseResourceImpl(
      final CreateWarehouseOperation createWarehouseOperation,
      final ReplaceWarehouseOperation replaceWarehouseOperation,
      final ArchiveWarehouseOperation archiveWarehouseOperation,
      final WarehouseStore warehouseStore
  ) {
    this.createWarehouseOperation = createWarehouseOperation;
    this.replaceWarehouseOperation = replaceWarehouseOperation;
    this.archiveWarehouseOperation = archiveWarehouseOperation;
    this.warehouseStore = warehouseStore;
  }

  @Override
  public List<Warehouse> listAllWarehousesUnits() {
    return warehouseStore.getAll().stream()
        .map(this::toWarehouseResponse)
        .toList();
  }

  @Override
  public Warehouse createANewWarehouseUnit(@NotNull final Warehouse data) {
    final var domainWarehouse = toWarehouseDomain(data);

    createWarehouseOperation.create(domainWarehouse);

    return toWarehouseResponse(domainWarehouse);
  }

  @Override
  public Warehouse getAWarehouseUnitByID(final String id) {
    return warehouseStore.findByBusinessUnitCode(id)
        .filter(warehouse -> !warehouse.isArchived())
        .map(this::toWarehouseResponse)
        .orElseThrow(() -> new WarehouseNotFoundException(id));
  }

  @Override
  public void archiveAWarehouseUnitByID(final String id) {
    final var warehouse = warehouseStore.findByBusinessUnitCode(id)
        .orElseThrow(() -> new WarehouseNotFoundException(id));

    archiveWarehouseOperation.archive(warehouse);
  }

  @Override
  public Warehouse replaceTheCurrentActiveWarehouse(final String businessUnitCode, @NotNull final Warehouse data) {
    final var newWarehouse = toWarehouseDomain(data);
    newWarehouse.businessUnitCode = businessUnitCode;

    replaceWarehouseOperation.replace(newWarehouse);

    return warehouseStore.findByBusinessUnitCode(businessUnitCode)
        .map(this::toWarehouseResponse)
        .orElseThrow(() -> new WarehouseNotFoundException(businessUnitCode));
  }

  private com.fulfilment.application.monolith.warehouses.domain.models.Warehouse toWarehouseDomain(
      final Warehouse data) {

    if (data == null) {
      throw new IllegalArgumentException("Warehouse request cannot be null");
    }

    final var warehouse = new com.fulfilment.application.monolith.warehouses.domain.models.Warehouse();

    warehouse.businessUnitCode = data.getBusinessUnitCode();
    warehouse.location = data.getLocation();
    warehouse.capacity = data.getCapacity();
    warehouse.stock = data.getStock();

    return warehouse;
  }

  private Warehouse toWarehouseResponse(
      final com.fulfilment.application.monolith.warehouses.domain.models.Warehouse domainWarehouse) {
    final Warehouse response = new Warehouse();

    response.setBusinessUnitCode(domainWarehouse.businessUnitCode);
    response.setLocation(domainWarehouse.location);
    response.setCapacity(domainWarehouse.capacity);
    response.setStock(domainWarehouse.stock);

    return response;
  }
}
