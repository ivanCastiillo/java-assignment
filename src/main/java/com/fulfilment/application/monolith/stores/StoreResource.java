package com.fulfilment.application.monolith.stores;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fulfilment.application.monolith.stores.StoreEvent.StoreData;
import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;
import com.fulfilment.application.monolith.helpers.ConstantsHelper.HttpCodeResponseStatus;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.List;

import org.jboss.logging.Logger;

import static com.fulfilment.application.monolith.helpers.StringHelper.isMissing;
import static com.fulfilment.application.monolith.helpers.StringHelper.isPresent;
import static java.text.MessageFormat.format;

@Path("store")
@ApplicationScoped
@Produces("application/json")
@Consumes("application/json")
public class StoreResource {

  private final Event<StoreEvent> storeEvents;

  @Inject
  public StoreResource(final Event<StoreEvent> storeEvents) {
    this.storeEvents = storeEvents;
  }

  private static final Logger LOGGER = Logger.getLogger(StoreResource.class.getName());

  @GET
  public List<Store> get() {
    return Store.listAll(Sort.by("name"));
  }

  @GET
  @Path("{id}")
  public Store getSingle(Long id) {
    Store entity = Store.findById(id);
    if (entity == null) {
      throw new WebApplicationException(format(ErrorMessage.STORE_NOT_FOUND, id), Status.NOT_FOUND);
    }
    return entity;
  }

  @POST
  @Transactional
  public Response create(final Store store) {
    if (store.id != null) {
      throw new WebApplicationException(ErrorMessage.STORE_ID_INVALIDLY, HttpCodeResponseStatus.UNPROCESSABLE_ENTITY);
    }

    store.persist();

    storeEvents.fire(
        new StoreEvent(
            StoreEvent.Operation.CREATE,
            StoreData.from(store)
        )
    );

    return Response.ok(store)
        .status(Status.CREATED)
        .build();
  }

  @PUT
  @Path("{id}")
  @Transactional
  public Store update(final Long id, final Store updatedStore) {
    if (isMissing(updatedStore.getName())) {
      throw new WebApplicationException(ErrorMessage.STORE_NAME_MISSED, HttpCodeResponseStatus.UNPROCESSABLE_ENTITY);
    }

    final Store entity = Store.findById(id);

    if (entity == null) {
      throw new WebApplicationException(format(ErrorMessage.STORE_NOT_FOUND, id), Status.NOT_FOUND);
    }

    entity.setName(updatedStore.getName());
    entity.setQuantityProductsInStock(updatedStore.getQuantityProductsInStock());

    storeEvents.fire(
        new StoreEvent(
            StoreEvent.Operation.UPDATE,
            StoreData.from(entity)
        )
    );

    return entity;
  }

  @PATCH
  @Path("{id}")
  @Transactional
  public Store patch(final Long id, final Store updatedStore) {
    if (isMissing(updatedStore.getName())) {
      throw new WebApplicationException(ErrorMessage.STORE_NAME_MISSED, HttpCodeResponseStatus.UNPROCESSABLE_ENTITY);
    }

    final Store entity = Store.findById(id);

    if (entity == null) {
      throw new WebApplicationException(format(ErrorMessage.STORE_NOT_FOUND, id), Status.NOT_FOUND);
    }

    entity.setName(updatedStore.getName());

    if (updatedStore.getQuantityProductsInStock() != 0) {
      entity.setQuantityProductsInStock(updatedStore.getQuantityProductsInStock());
    }

    storeEvents.fire(
        new StoreEvent(
            StoreEvent.Operation.UPDATE,
            StoreData.from(entity)
        )
    );

    return entity;
  }

  @DELETE
  @Path("{id}")
  @Transactional
  public Response delete(Long id) {
    Store entity = Store.findById(id);
    if (entity == null) {
      throw new WebApplicationException(format(ErrorMessage.STORE_NOT_FOUND, id), Status.NOT_FOUND);
    }
    entity.delete();
    return Response.status(Status.NO_CONTENT).build();
  }

  @Provider
  public static class ErrorMapper implements ExceptionMapper<Exception> {

    private final ObjectMapper objectMapper;

    @Inject
    public ErrorMapper(final ObjectMapper objectMapper) {
      this.objectMapper = objectMapper;
    }

    @Override
    public Response toResponse(Exception exception) {
      LOGGER.error(ErrorMessage.REQUEST_NOT_HANDLE, exception);

      final int code = exception instanceof WebApplicationException
          ? ((WebApplicationException) exception).getResponse().getStatus()
          : Status.INTERNAL_SERVER_ERROR.getStatusCode();

      final ObjectNode exceptionJson = objectMapper.createObjectNode();
      exceptionJson.put("exceptionType", exception.getClass().getName());
      exceptionJson.put("code", code);

      if (isPresent(exception.getMessage())) {
        exceptionJson.put("error", exception.getMessage());
      }

      return Response.status(code)
          .entity(exceptionJson)
          .build();
    }
  }
}
