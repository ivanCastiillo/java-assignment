package com.fulfilment.application.monolith.warehouses.adapters.restapi.exceptions;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.InvalidWarehouseException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public final class InvalidWarehouseExceptionMapper implements ExceptionMapper<InvalidWarehouseException> {

  @Override
  public Response toResponse(final InvalidWarehouseException exception) {
    return Response.status(Response.Status.BAD_REQUEST)
        .entity(exception.getMessage())
        .build();
  }
}
