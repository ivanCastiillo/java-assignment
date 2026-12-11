package com.fulfilment.application.monolith.warehouses.domain.exceptions;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;

import static java.text.MessageFormat.format;

public class WarehouseAlreadyExistsException extends WarehouseConflictException {

  public WarehouseAlreadyExistsException(final String businessUnitCode) {
    super(format(ErrorMessage.WAREHOUSE_ALREADY_EXISTS, businessUnitCode));
  }
}
