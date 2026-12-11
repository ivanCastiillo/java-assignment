package com.fulfilment.application.monolith.warehouses.adapters.restapi.exceptions;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public final class WarehouseNotFoundExceptionMapper implements ExceptionMapper<WarehouseNotFoundException> {

  @Override
  public Response toResponse(final WarehouseNotFoundException exception) {
    return Response.status(Response.Status.NOT_FOUND)
        .entity(exception.getMessage())
        .build();
  }
}
