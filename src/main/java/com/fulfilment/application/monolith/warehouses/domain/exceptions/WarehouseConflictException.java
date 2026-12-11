package com.fulfilment.application.monolith.warehouses.domain.exceptions;

public abstract class WarehouseConflictException extends RuntimeException {

  protected WarehouseConflictException(final String message) {
    super(message);
  }

  protected WarehouseConflictException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
