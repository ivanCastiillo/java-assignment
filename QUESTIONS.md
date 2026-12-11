# Questions

Here we have 3 questions related to the code base for you to answer. It is not about right or wrong, but more about what's the reasoning behind your decisions.

1. In this code base, we have some different implementation strategies when it comes to database access layer and manipulation. If you would maintain this code base, would you refactor any of those? Why?

**Answer:**
```txt
Yes, I would refactor to standardize on a single approach. Currently three patterns exist:

1. Store: Active Record (entity extends PanacheEntity) - business logic mixed with persistence
2. Product: Repository Pattern (separate PanacheRepository) - better separation but still coupled
3. Warehouse: Hexagonal Architecture (port/adapter with domain/DB entity mapping) - full isolation

Recommended refactor: Migrate Store and Product to Warehouse's hexagonal approach.

Reasons:
- Consistency: One pattern easier to maintain and onboard new developers
- Testability: Domain logic isolated from persistence (see existing ArchiveWarehouseUseCaseTest.java, CreateWarehouseUseCaseTest.java which mock the port interface)
- Flexibility: Can swap database implementation without touching domain logic
- Domain purity: Business models (Warehouse.java) independent of JPA annotations, database concerns

Active Record (Store) tightly couples entity lifecycle to business operations. Product's repository pattern is better but still exposes Panache/JPA directly to business layer.

Warehouse pattern allows unit testing use cases without database, as shown in test/warehouses/domain/usecases/. Product and Store lack this capability.

Trade-off: More boilerplate (DbStore mapper, StoreRepository adapter, StoreStore port). Worth it for projects expecting growth, complex business rules, or team scaling.
```
----
2. When it comes to API spec and endpoints handlers, we have an Open API yaml file for the `Warehouse` API from which we generate code, but for the other endpoints - `Product` and `Store` - we just coded directly everything. What would be your thoughts about what are the pros and cons of each approach and what would be your choice?

**Answer:**
```txt
Pros and Cons:

OpenAPI-First (Warehouse):
Pros:
  - Contract-first: API spec is single source of truth, shared with consumers before implementation
  - Type safety: Generated interfaces and beans prevent drift between spec and code
  - Documentation: Interactive Swagger UI auto-generated from yaml
  - Validation: Compiler enforces implementation matches spec (WarehouseResourceImpl must implement generated interface)
  - Consistency: Multiple services can share contract standards
Cons:
  - Build complexity: Code generation step, generated code not in source control (target/)
  - Tooling friction: IDE may not recognize generated code without manual configuration (see README line 87)
  - Slower iteration: Change spec → regenerate → implement. For rapid prototyping, feels heavyweight
  - Less control: Generated bean structure may not match internal domain model (requires mapping)

Code-First (Product/Store):
Pros:
  - Fast iteration: Write endpoint, test immediately. No generation step
  - Full control: JAX-RS annotations directly on resource methods
  - Simpler setup: No generator plugin, no extra configuration
  - Easier debugging: All code visible in source tree
Cons:
  - Drift risk: Implementation and documentation can diverge over time
  - Manual work: Writing OpenAPI spec after-the-fact is tedious and often skipped
  - No contract enforcement: Client-breaking changes not caught at compile time
  - Inconsistency: Each developer may structure endpoints differently

My choice: OpenAPI-First for public/external APIs, Code-First for internal/rapid prototypes.

Reasoning:
- External APIs benefit from contract enforcement and consumer collaboration
- Internal APIs between microservices benefit from spec-driven consistency
- Early-stage features benefit from code-first speed, can migrate to spec later
- For this codebase: Warehouse is the most complex (hexagonal architecture suggests it's core domain). Product/Store are simpler CRUD. The choice matches the criticality - good instinct. Would standardize as project matures.

Practical approach: Use quarkus-smallrye-openapi to generate OpenAPI from code-first endpoints automatically, getting documentation without generation overhead. Best of both worlds for internal APIs.
```
----
3. Given the need to balance thorough testing with time and resource constraints, how would you prioritize and implement tests for this project? Which types of tests would you focus on, and how would you ensure test coverage remains effective over time?

**Answer:**
```txt
Prioritization (high to low):

1. Domain Use Case Unit Tests (Warehouse pattern)
   Priority: CRITICAL
   What: Test business logic in isolation (ArchiveWarehouseUseCaseTest, CreateWarehouseUseCaseTest, ReplaceWarehouseUseCaseTest)
   Why: Core business rules must be correct. Fast, no database, easy to maintain
   Coverage target: 90%+ on domain layer
   Current state: Exists for Warehouse, missing for Product/Store

2. API Integration Tests (REST endpoints with test database)
   Priority: HIGH
   What: ProductEndpointTest-style tests for all CRUD operations
   Why: Catch integration issues, verify HTTP contracts, database interactions
   Coverage target: Happy path + critical error cases per endpoint
   Current state: Product has basic coverage, Store/Warehouse missing endpoint tests
   
3. Repository Adapter Tests
   Priority: MEDIUM
   What: Test database mapping (DbWarehouse ↔ Warehouse conversion, queries)
   Why: Ensure persistence layer works correctly, catch ORM issues
   Coverage target: All custom queries, complex mappings
   Current state: Missing. LocationGatewayTest exists but incomplete

4. Contract Tests (API spec validation)
   Priority: MEDIUM (if external consumers exist)
   What: Verify responses match OpenAPI spec using Pact or similar
   Why: Prevent breaking changes for API consumers
   Current state: Not present

5. End-to-End Tests
   Priority: LOW (defer until system stabilizes)
   What: Full workflow tests across multiple APIs
   Why: Catch integration issues between modules
   Coverage target: Critical business flows only
   
Implementation approach:

Short-term (next sprint):
- Add domain unit tests for Store and Product (mirror Warehouse pattern)
- Add endpoint integration tests for Store and Warehouse (mirror ProductEndpointTest)
- Enforce test-per-bug policy: Every production defect must have a failing test first

Mid-term (2-3 sprints):
- Repository adapter tests for all custom queries (WarehouseRepository line 74-77 JPQL needs test)
- Mutation testing with Pitest to find weak assertions
- Jacoco coverage gate already configured (60% minimum at pom.xml:233). Increase to 75% once domain tests added

Long-term:
- Contract tests if external API consumers added
- Architectural fitness functions (ArchUnit) to enforce hexagonal boundaries
- Performance tests for endpoints with pagination/filtering

Coverage maintenance:
- CI/CD: Fail build on coverage drop (Jacoco check already configured in pom.xml eclipse profile)
- Pull request template: "Tests added?" checkbox
- Test review: Code reviews must verify test quality, not just existence
- Quarterly test debt review: Identify untested hot paths from production logs
- Coverage by layer dashboard: Track domain vs adapter vs endpoint coverage separately

Key principle: Test the most valuable and volatile code first. Domain logic (use cases) is both. Database schemas are low volatility. UI/API contracts are high value if external consumers exist.

For this project specifically: Warehouse tests show the right pattern. Extend that pattern to Product and Store before adding lower-priority test types. The 60% Jacoco minimum (pom.xml:233) is good; increase it progressively as tests are added.
```