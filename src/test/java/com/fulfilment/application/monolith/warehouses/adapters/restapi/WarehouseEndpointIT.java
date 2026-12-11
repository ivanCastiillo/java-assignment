package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.mockito.AdditionalMatchers.not;

import io.quarkus.test.junit.QuarkusIntegrationTest;
import jakarta.ws.rs.core.Response.Status;
import org.junit.jupiter.api.Test;

@QuarkusIntegrationTest
public class WarehouseEndpointIT {

  private static final String PATH = "warehouse";

  @Test
  public void testSimpleListWarehouses() {

    given()
        .when()
        .get(PATH)
        .then()
        .statusCode(Status.OK.getStatusCode())
        .body(containsString("MWH.001"), containsString("MWH.012"), containsString("MWH.023"));
  }

  @Test
  public void testGetWarehouseById() {
    given()
        .when()
        .get(PATH + "/1")
        .then()
        .statusCode(Status.OK.getStatusCode())
        .body(containsString("ZWOLLE-001"));
  }

  @Test
  public void testGetNonExistingWarehouse() {
    given()
        .when()
        .get(PATH + "/NON_EXISTING")
        .then()
        .statusCode(Status.NOT_FOUND.getStatusCode());
  }

  @Test
  public void testArchiveWarehouse() {
    given()
        .when()
        .delete(PATH + "/1")
        .then()
        .statusCode(Status.NO_CONTENT.getStatusCode());

    given()
        .when()
        .get(PATH)
        .then()
        .statusCode(200)
        .body(
            not(containsString("ZWOLLE-001")),
            containsString("AMSTERDAM-001"),
            containsString("TILBURG-001")
        );

    given()
        .when()
        .get(PATH + "/1")
        .then()
        .statusCode(Status.NOT_FOUND.getStatusCode());
  }

  @Test
  public void testCreateWarehouse() {
    final String warehouse = """
            {
                "businessUnitCode": "TEST-001",
                "location": "MADRID-001",
                "capacity": 1000,
                "stock": 100
            }
            """;

    given()
        .contentType("application/json")
        .body(warehouse)
        .when()
        .post(PATH)
        .then()
        .statusCode(Status.CREATED.getStatusCode())
        .body(containsString("TEST-001"), containsString("MADRID-001"));
  }

  @Test
  public void testReplaceWarehouse() {
    final String warehouse = """
            {
                "businessUnitCode": "IGNORED",
                "location": "MADRID-002",
                "capacity": 2000,
                "stock": 500
            }
            """;

    given()
        .contentType("application/json")
        .body(warehouse)
        .when()
        .put(PATH + "/1")
        .then()
        .statusCode(Status.OK.getStatusCode())
        .body(containsString("ZWOLLE-001"), containsString("MADRID-002"));
  }
}
