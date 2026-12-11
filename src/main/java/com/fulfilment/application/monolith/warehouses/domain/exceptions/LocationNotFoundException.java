package com.fulfilment.application.monolith.warehouses.domain.exceptions;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;

import static java.text.MessageFormat.format;

public final class LocationNotFoundException extends RuntimeException {

  public LocationNotFoundException(final String identifier) {
    super(format(ErrorMessage.LOCATION_NOT_FOUND, identifier));
  }
}
