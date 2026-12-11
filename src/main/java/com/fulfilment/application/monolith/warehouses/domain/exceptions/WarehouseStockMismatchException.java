package com.fulfilment.application.monolith.warehouses.domain.exceptions;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;

import static java.text.MessageFormat.format;

public class WarehouseStockMismatchException extends WarehouseConflictException {

  public WarehouseStockMismatchException(final Integer expectedStock, final Integer actualStock) {
    super(format(ErrorMessage.WAREHOUSE_MISMATCH, expectedStock, actualStock));
  }
}
