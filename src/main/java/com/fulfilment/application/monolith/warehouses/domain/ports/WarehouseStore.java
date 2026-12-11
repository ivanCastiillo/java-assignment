package com.fulfilment.application.monolith.warehouses.domain.ports;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import java.util.List;
import java.util.Optional;

public interface WarehouseStore {

  List<Warehouse> getAll();

  void create(final Warehouse warehouse);

  void update(final Warehouse warehouse);

  void remove(final Warehouse warehouse);

  Optional<Warehouse> findByBusinessUnitCode(final String buCode);

  long countActiveByLocation(final String location);

  long sumActiveCapacityByLocation(final String location);
}
