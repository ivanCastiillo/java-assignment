package com.fulfilment.application.monolith.warehouses.domain.models;

import java.time.LocalDateTime;

public class Warehouse {

  // unique identifier
  public String businessUnitCode;

  public String location;

  public Integer capacity;

  public Integer stock;

  public LocalDateTime createdAt;

  public LocalDateTime archivedAt;

  public boolean isArchived() {
    return archivedAt != null;
  }

  public boolean canStoreStock(final Integer stockToStore) {
    return stockToStore != null
        && stockToStore >= 0
        && capacity != null
        && stockToStore <= capacity;
  }
}
