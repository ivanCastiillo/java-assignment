package com.fulfilment.application.monolith.warehouses.adapters.restapi.exceptions;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseConflictException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class WarehouseConflictExceptionMapper implements ExceptionMapper<WarehouseConflictException> {

  @Override
  public Response toResponse(final WarehouseConflictException exception) {
    return Response.status(Response.Status.CONFLICT)
        .entity(exception.getMessage())
        .build();
  }
}
