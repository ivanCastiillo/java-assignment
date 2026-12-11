# Unit Test Documentation – Warehouse

## 1. Objective

The objective of unit tests is to verify that warehouse management operations comply with the business rules defined for their creation, querying, replacement, and archiving.

The tests focus on the application's use cases and verify both correct results and the handling of invalid and exceptional situations.

## 2. Technologies Used

- **JUnit 5**: a framework for implementing and running tests.
- **Mockito**: creation of mocks to isolate use cases from their dependencies.
- **AssertJ / JUnit Assertions**: verification of results and exceptions.

The use case tests are pure unit tests: they do not need to initialize the Quarkus context or connect to a database.

## 3. Test Scenarios

### 3.1. Creating a Warehouse

#### Positive Cases

- Create a warehouse with valid data.
- Create a warehouse when the location exists and has available capacity.
- Create a warehouse when the location has not reached the maximum number of warehouses.

#### Negative and Error Cases

- Attempt to create a warehouse with a duplicate `businessUnitCode`.
- Attempt to create a warehouse associated with a nonexistent location.
- Attempt to exceed the location's maximum capacity.
- Attempt to exceed the maximum number of warehouses allowed for the location.
- Attempt to create a warehouse with zero, negative, or no capacity.
- Attempt to create a warehouse with negative stock.
- Attempting to create a warehouse whose stock exceeds its capacity.

### 3.2. Replacing a Warehouse

#### Successful Cases

- Replacing an existing warehouse while retaining the previous stock.
- Increasing or modifying the capacity without losing compatibility with the existing stock.
- Replacing a warehouse at another location that has sufficient capacity and storage spaces.

#### Negative and Error Cases

- Attempting to replace a nonexistent warehouse.
- Attempting to replace an archived warehouse.
- Attempting to modify the stock during the replacement.
- Attempting to set a capacity lower than the existing stock.
- Attempting to replace it using a nonexistent location.
- Attempting to exceed the capacity or the maximum number of warehouses at the new location.

### 3.3. Archiving a Warehouse

#### Successful Cases

- Archive an active warehouse.
- Verify that the archive date is set.
- Verify that the record is updated and not physically deleted.

#### Failure and Error Cases

- Attempting to archive a nonexistent warehouse.
- Attempting to archive a warehouse that is already archived.

### 3.4. Querying Warehouses

#### Positive Cases

- Retrieve an existing warehouse.
- Retrieve the list of warehouses.

#### Negative and Error Cases

- Query a nonexistent warehouse.
- Query an archived warehouse using an operation that only allows querying active warehouses.

## 4. Acceptance Criteria

- All valid operations must be completed correctly.
- Invalid inputs must trigger the corresponding domain exception.
- Conflicts with business rules must trigger conflict exceptions.
- Failed operations must not modify or persist any information.
- Tests must run independently, without relying on a live database.

## 5. Running the Tests

### Run all tests
```bash
./mvnw test
```

### Run only warehouse use case tests
```bash
./mvnw test -Dtest="*WarehouseUseCaseTest"
```

### Run with coverage report
```bash
./mvnw clean test jacoco:report
```

Coverage report will be available at: `target/site/jacoco/index.html`

## 6. Test Structure

```
src/test/java/
└── com/fulfilment/application/monolith/
    ├── warehouses/domain/usecases/
    │   ├── CreateWarehouseUseCaseTest.java
    │   ├── ReplaceWarehouseUseCaseTest.java
    │   └── ArchiveWarehouseUseCaseTest.java
    ├── products/
    │   └── ProductEndpointTest.java
    └── location/
        └── LocationGatewayTest.java
```

## 7. Test Conventions

- **Test method naming**: `should[ExpectedBehavior]_when[StateUnderTest]`
  - Example: `shouldThrowException_whenBusinessUnitCodeAlreadyExists`
- **Given-When-Then structure**: Tests follow the AAA pattern (Arrange-Act-Assert)
- **Mocking strategy**: Only external dependencies (repositories, gateways) are mocked
- **Test independence**: Each test sets up its own data and does not depend on execution order

## 8. Example Test

```java
@Test
void shouldCreateWarehouse_whenAllValidationsPass() {
    // Given
    Warehouse warehouse = Warehouse.builder()
        .businessUnitCode("TEST-001")
        .location("ZWOLLE-001")
        .capacity(50)
        .stock(10)
        .build();
    
    when(warehouseStore.findByBusinessUnitCode("TEST-001"))
        .thenReturn(Optional.empty());
    when(locationGateway.resolveByIdentifier("ZWOLLE-001"))
        .thenReturn(Optional.of(location));
    when(warehouseStore.countActiveByLocation("ZWOLLE-001"))
        .thenReturn(0L);
    when(warehouseStore.sumActiveCapacityByLocation("ZWOLLE-001"))
        .thenReturn(0L);
    
    // When
    Warehouse result = createWarehouseUseCase.create(warehouse);
    
    // Then
    assertThat(result).isNotNull();
    assertThat(result.businessUnitCode()).isEqualTo("TEST-001");
    verify(warehouseStore).create(any(Warehouse.class));
}
```

## 9. Coverage Targets

- **Domain Use Cases**: 90%+ line coverage
- **Adapters (Repositories)**: 75%+ line coverage  
- **Endpoints**: 80%+ line coverage
- **Overall Project**: 60% minimum (enforced by Jacoco in pom.xml)

## 10. Continuous Improvement

- Add tests for every bug fix
- Update tests when business rules change
- Review test coverage reports regularly
- Refactor tests to improve readability and maintainability
