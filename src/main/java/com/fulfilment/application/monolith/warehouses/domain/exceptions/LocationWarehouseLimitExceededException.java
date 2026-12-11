package com.fulfilment.application.monolith.warehouses.domain.exceptions;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;

import static java.text.MessageFormat.format;

public class LocationWarehouseLimitExceededException extends WarehouseConflictException {

  public LocationWarehouseLimitExceededException(final String location) {
    super(format(ErrorMessage.LOCATION_WAREHOUSE_LIMIT_EXCEEDED, location));
  }
}
