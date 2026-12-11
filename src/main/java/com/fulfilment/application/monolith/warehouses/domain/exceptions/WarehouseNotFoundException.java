package com.fulfilment.application.monolith.warehouses.domain.exceptions;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;

import static java.text.MessageFormat.format;

public final class WarehouseNotFoundException extends RuntimeException {
  public WarehouseNotFoundException(final String businessUnitCode) {
    super(format(ErrorMessage.WAREHOUSE_NOT_FOUND, businessUnitCode));
  }
}
