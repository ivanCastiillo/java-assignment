package com.fulfilment.application.monolith.stores;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;

import java.util.Objects;

public record StoreEvent(Operation operation, StoreData store) {

  public StoreEvent {
    Objects.requireNonNull(operation, ErrorMessage.OPERATION_NOT_NULL);
    Objects.requireNonNull(store, ErrorMessage.STORE_NOT_NULL);
  }

  public enum Operation {
    CREATE,
    UPDATE
  }

  public record StoreData(Long id, String name, int quantityProductsInStock) {

    public StoreData {
      Objects.requireNonNull(name, ErrorMessage.STORE_NAME_NOT_NULL);
    }

    public static StoreData from(final Store store) {
      Objects.requireNonNull(store, ErrorMessage.STORE_NOT_NULL);

      return new StoreData(
          store.id,
          store.name,
          store.quantityProductsInStock
      );
    }

    public Store toStore() {
      final Store store = new Store();
      store.id = id;
      store.name = name;
      store.quantityProductsInStock = quantityProductsInStock;

      return store;
    }
  }
}