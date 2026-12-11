package com.fulfilment.application.monolith.stores;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;

@ApplicationScoped
public class StoreEventObserver {

  private final LegacyStoreManagerGateway legacyStoreManagerGateway;

  @Inject
  public StoreEventObserver(final LegacyStoreManagerGateway legacyStoreManagerGateway) {
    this.legacyStoreManagerGateway = legacyStoreManagerGateway;
  }

  public void onStoreEvent(@Observes(during = TransactionPhase.AFTER_SUCCESS) final StoreEvent event) {
    final Store store = event.store().toStore();

    switch (event.operation()) {
      case CREATE ->
          legacyStoreManagerGateway.createStoreOnLegacySystem(store);

      case UPDATE ->
          legacyStoreManagerGateway.updateStoreOnLegacySystem(store);
    }
  }
}
