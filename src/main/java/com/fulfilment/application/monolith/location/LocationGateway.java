package com.fulfilment.application.monolith.location;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.fulfilment.application.monolith.helpers.StringHelper.isMissing;

@ApplicationScoped
public final class LocationGateway implements LocationResolver {

  private static final List<Location> LOCATIONS = new ArrayList<>();

  static {
    LOCATIONS.add(new Location("ZWOLLE-001", 1, 40));
    LOCATIONS.add(new Location("ZWOLLE-002", 2, 50));
    LOCATIONS.add(new Location("AMSTERDAM-001", 5, 100));
    LOCATIONS.add(new Location("AMSTERDAM-002", 3, 75));
    LOCATIONS.add(new Location("TILBURG-001", 1, 40));
    LOCATIONS.add(new Location("HELMOND-001", 1, 45));
    LOCATIONS.add(new Location("EINDHOVEN-001", 2, 70));
    LOCATIONS.add(new Location("VETSBY-001", 1, 90));
  }

  @Override
  public Optional<Location> resolveByIdentifier(final String identifier) {
    if (isMissing(identifier)) {
      throw new IllegalArgumentException(ErrorMessage.LOCATION_ILEGAL_ARGUMENT);
    }

    return LOCATIONS.stream()
        .filter(location -> identifier.equals(location.getIdentification()))
        .findFirst();
  }
}
