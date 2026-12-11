package com.fulfilment.application.monolith.warehouses.domain.exceptions;

public final class InvalidWarehouseException extends RuntimeException {

  public InvalidWarehouseException(final String message) {
    super(message);
  }
}
