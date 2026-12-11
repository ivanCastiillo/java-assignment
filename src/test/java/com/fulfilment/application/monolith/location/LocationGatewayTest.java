package com.fulfilment.application.monolith.location;

import com.fulfilment.application.monolith.helpers.ConstantsHelper.ErrorMessage;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocationGatewayTest {

  private LocationGateway locationGateway;

  @BeforeEach
  void setUp() {
    locationGateway = new LocationGateway();
  }

  @Test
  void testWhenResolveExistingLocationShouldReturnLocation() {

    final Optional<Location> result = locationGateway.resolveByIdentifier("ZWOLLE-001");

    assertTrue(result.isPresent());
    assertEquals("ZWOLLE-001", result.get().getIdentification());
    assertEquals(1, result.get().getMaxNumberOfWarehouses());
    assertEquals(40, result.get().getMaxCapacity());
  }

  @Test
  void testWhenResolveNonExistingLocationShouldReturnEmpty() {

    final Optional<Location> result = locationGateway.resolveByIdentifier("UNKNOWN-001");

    assertTrue(result.isEmpty());
  }

  @Test
  void testWhenResolveLocationWithNullIdentifierShouldThrowException() {

    final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> locationGateway.resolveByIdentifier(null));

    assertEquals(ErrorMessage.LOCATION_ILEGAL_ARGUMENT, exception.getMessage());
  }

  @ParameterizedTest
  @MethodSource("missingIdentifiers")
  void testWhenResolveLocationWithMissingIdentifierShouldThrowException(final String identifier) {

    final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> locationGateway.resolveByIdentifier(identifier));

    assertEquals(ErrorMessage.LOCATION_ILEGAL_ARGUMENT, exception.getMessage());
  }

  static Stream<String> missingIdentifiers() {
    return Stream.of(
        "",
        " ",
        "\t",
        "\n"
    );
  }

  @ParameterizedTest
  @MethodSource("existingIdentifiers")
  void testWhenResolveAnyExistingLocationShouldReturnLocation(final String identifier) {

    final Optional<Location> result = locationGateway.resolveByIdentifier(identifier);

    assertTrue(result.isPresent());
    assertEquals(identifier, result.get().getIdentification());
  }

  static Stream<String> existingIdentifiers() {
    return Stream.of(
        "ZWOLLE-001",
        "ZWOLLE-002",
        "AMSTERDAM-001",
        "AMSTERDAM-002",
        "TILBURG-001",
        "HELMOND-001",
        "EINDHOVEN-001",
        "VETSBY-001"
    );
  }

  @Test
  void testWhenResolveIdentifierWithDifferentCaseShouldReturnEmpty() {
    final Optional<Location> result = locationGateway.resolveByIdentifier("zwolle-001");

    assertTrue(result.isEmpty());
  }

  @Test
  void testWhenResolveIdentifierWithTrailingSpacesShouldReturnEmpty() {
    final Optional<Location> result = locationGateway.resolveByIdentifier("ZWOLLE-001 ");

    assertTrue(result.isEmpty());
  }
}
