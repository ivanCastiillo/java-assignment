package com.fulfilment.application.monolith.warehouses.domain.exceptions;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;

import static java.text.MessageFormat.format;

public class LocationCapacityExceededException extends WarehouseConflictException {

  public LocationCapacityExceededException(final String location) {
    super(format(ErrorMessage.LOCATION_CAPACITY_EXCEEDED, location));
  }
}
