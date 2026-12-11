package com.fulfilment.application.monolith.warehouses.adapters.database;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;
import com.fulfilment.application.monolith.helpers.ConstantsHelper.Table;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityNotFoundException;

import java.util.List;
import java.util.Optional;

import static java.text.MessageFormat.format;

@ApplicationScoped
public class WarehouseRepository implements WarehouseStore, PanacheRepository<DbWarehouse> {

  private static final String QUERY_COUNT_ACTIVE_BY_LOCATION = "location = ?1 and archivedAt is null";

  private static final String QUERY_SUM_ACTIVE_CAPACITY_BY_LOCATION =
      """
      SELECT COALESCE(SUM(w.capacity), 0)
      FROM DbWarehouse w
      WHERE w.location = :location
        AND w.archivedAt IS NULL
      """;

  @Override
  public List<Warehouse> getAll() {
    return this.listAll().stream()
        .map(DbWarehouse::toWarehouse)
        .toList();
  }

  @Override
  public void create(final Warehouse warehouse) {
    final DbWarehouse dbWarehouse = DbWarehouse.fromWarehouse(warehouse);
    persist(dbWarehouse);
  }

  @Override
  public void update(final Warehouse warehouse) {
    final DbWarehouse dbWarehouse = find(Table.Warehouse.BUSINESS_UNIT_CODE, warehouse.businessUnitCode)
        .firstResultOptional()
        .orElseThrow(() -> new EntityNotFoundException(format(ErrorMessage.WAREHOUSE_NOT_FOUND, warehouse.businessUnitCode)));

    dbWarehouse.updateFrom(warehouse);
  }

  @Override
  public void remove(final Warehouse warehouse) {
    final DbWarehouse dbWarehouse = find(Table.Warehouse.BUSINESS_UNIT_CODE, warehouse.businessUnitCode)
        .firstResultOptional()
        .orElseThrow(() -> new EntityNotFoundException(format(ErrorMessage.WAREHOUSE_NOT_FOUND, warehouse.businessUnitCode)));

    delete(dbWarehouse);
  }

  @Override
  public Optional<Warehouse> findByBusinessUnitCode(final String businessUnitCode) {
    return find(Table.Warehouse.BUSINESS_UNIT_CODE, businessUnitCode)
        .firstResultOptional()
        .map(DbWarehouse::toWarehouse);
  }

  @Override
  public long countActiveByLocation(final String location) {
    return count(QUERY_COUNT_ACTIVE_BY_LOCATION, location);
  }

  @Override
  public long sumActiveCapacityByLocation(final String location) {
    final Long result = getEntityManager()
        .createQuery(QUERY_SUM_ACTIVE_CAPACITY_BY_LOCATION, Long.class)
        .setParameter(Table.Warehouse.LOCATION, location)
        .getSingleResult();

    return result != null ? result : 0L;
  }
}
