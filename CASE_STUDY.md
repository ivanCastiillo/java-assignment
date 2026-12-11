# Case Study Scenarios to discuss

## Scenario 1: Cost Allocation and Tracking
**Situation**: The company needs to track and allocate costs accurately across different Warehouses and Stores. The costs include labor, inventory, transportation, and overhead expenses.

**Task**: Discuss the challenges in accurately tracking and allocating costs in a fulfillment environment. Think about what are important considerations for this, what are previous experiences that you have you could related to this problem and elaborate some questions and considerations

**Questions you may have and considerations:**

**Key Questions:**
1. What is the granularity needed? Per-warehouse, per-location (8 locations exist: ZWOLLE-001, AMSTERDAM-001, etc.), per-product, per-store, or per-transaction?
2. Time dimension: Real-time tracking vs. daily/monthly batch allocation?
3. Shared costs: How to allocate overhead (management, IT systems) when a location has multiple warehouses (e.g., ZWOLLE-001 allows up to 5 warehouses)?
4. Intercompany transfers: If products move between warehouses, how are transportation costs split?
5. Variable vs. fixed costs: Labor scales with volume; rent is fixed per warehouse. Different allocation drivers needed?
6. Accuracy vs. speed trade-off: Precise activity-based costing (ABC) vs. simplified percentage allocation?
7. Historical data: When a warehouse is archived (soft delete with `archivedAt` timestamp), must costs remain queryable indefinitely for audits?
8. Currency and tax jurisdiction: Do different locations (Zwolle, Amsterdam, Tilburg, Helmond, Eindhoven, Vetsby) have different VAT rates or currencies?

**Challenges:**

1. **Multi-tenancy of costs**: A warehouse (capacity 40-100 units) stores multiple products. Labor cost for picking order applies to which product? Need activity driver (e.g., pick count per SKU).

2. **Temporal allocation**: Warehouse created at time T1, archived at T2, replaced at T3 reusing same `businessUnitCode`. Cost history must distinguish these periods despite shared identifier.

3. **Stock-in-transit**: Product moved from Warehouse A to Warehouse B. Transportation cost belongs to which entity? Origin warehouse, destination warehouse, or the transfer transaction itself?

4. **Idle capacity**: Warehouse capacity=100, stock=20. How to allocate fixed costs? Based on actual stock (20%) or committed capacity (100%)? Underutilization penalty?

5. **Shared resources**: Multiple warehouses at same location share loading dock, security staff. Direct allocation impossible; need cost pooling + allocation keys (e.g., proportional to warehouse capacity or transaction volume).

6. **Data latency**: Labor hours reported weekly, inventory counted daily, transportation invoiced monthly. Different data freshness requires reconciliation logic or accrual estimates.

7. **System integration**: Current codebase has Product.price (BigDecimal, lines Product.java:23) but no Warehouse cost fields. Financial data lives in external ERP. Synchronization boundary and consistency guarantees?

8. **Replacement edge case**: ReplaceWarehouseUseCase preserves `businessUnitCode` and `createdAt` (lines 66-67). If costs are keyed by businessUnitCode, the replacement event must trigger cost reallocation or historical segmentation by date range.

**Important Considerations:**

1. **Chart of accounts mapping**: Define cost categories (COGS, labor, transport, overhead) and map to warehouse/store dimensions. Example schema:
   - CostEntry: id, businessUnitCode, storeId, costCategory, amount, effectiveDate, recordedAt
   - Indexing: (businessUnitCode, effectiveDate) for time-slice queries during replacement periods

2. **Allocation drivers**: 
   - Labor: pick/pack transactions per product per warehouse
   - Inventory holding: average daily stock value per product
   - Transportation: weight/volume per shipment
   - Overhead: warehouse capacity percentage at location level

3. **Auditability**: Immutable cost records. Never update; always insert new adjustment entries with reference to original. Critical for compliance.

4. **Performance**: Current system uses Panache ORM with PostgreSQL. Cost queries (sum by warehouse by month) need:
   - Partitioning by effectiveDate (monthly/yearly)
   - Materialized views for aggregated cost per businessUnitCode
   - JSONB columns for flexible cost category breakdown without schema changes

5. **Domain events**: Extend existing StoreEvent pattern (StoreResource.java:73-78) to CostEvent. Publish on warehouse replace/archive to trigger downstream cost allocation recalculation.

6. **Budget variance**: Compare allocated costs vs. budgeted costs per warehouse. Alert when variance exceeds threshold (e.g., labor cost +15% over budget).

7. **Archive impact**: ArchiveWarehouseUseCase sets `archivedAt` (line 43). Archived warehouses excluded from active capacity sums (WarehouseRepository.java:19). Cost system must similarly exclude archived warehouses from future cost allocation but preserve historical costs for reporting.

8. **Location-level rollup**: 8 locations with max 1-5 warehouses each (LocationGateway.java:19-28). Cost dashboards need location-level aggregation for regional P&L. Ensure cost schema supports both warehouse-level and location-level grouping.

**Related Experiences:**
- Multi-warehouse e-commerce: Used activity-based costing with pick-line-item as driver. Allocated shared costs (rent, utilities) by square footage.
- 3PL integration: Transportation cost allocated by shipment weight bands. Created cost accrual for in-transit shipments invoiced 2 weeks later.
- SaaS platform: Metered resource usage (API calls, storage GB) with hourly snapshots. Daily batch process allocated infrastructure costs proportionally. Similar approach applicable here: snapshot warehouse stock hourly, allocate inventory holding cost proportionally.

**Recommendation**: Start with simple driver-based allocation (labor by transaction count, overhead by capacity percentage). Iterate to activity-based costing as data quality improves. Prioritize auditability and temporal accuracy over real-time precision.

## Scenario 2: Cost Optimization Strategies
**Situation**: The company wants to identify and implement cost optimization strategies for its fulfillment operations. The goal is to reduce overall costs without compromising service quality.

**Task**: Discuss potential cost optimization strategies for fulfillment operations and expected outcomes from that. How would you identify, prioritize and implement these strategies?

**Questions you may have and considerations:**

**Key Questions:**
1. What is current cost baseline? Labor as % of revenue, transportation cost per order, warehouse cost per unit stored?
2. Service level agreements (SLAs): What is tolerable delivery time? Can we trade speed for cost (consolidate shipments)?
3. Seasonality: Are there peak periods (Q4 holidays)? Can we flex capacity (temporary staff, overflow to 3PL) vs. maintain fixed infrastructure?
4. Location strategy: 8 locations (Zwolle, Amsterdam, Tilburg, Helmond, Eindhoven, Vetsby) with max 1-5 warehouses each. Are all locations utilized efficiently? Can we consolidate?
5. Stock distribution: Products duplicated across warehouses or single-sourcing per region? Split-shipment cost vs. inventory duplication cost?
6. Technology readiness: Does existing system support optimization recommendations? Current codebase has basic CRUD; need analytics capabilities.
7. Change management: Can operations team adopt new workflows (e.g., wave picking, cross-docking) or is it greenfield vs. brownfield constraint?

**Cost Optimization Strategies:**

**1. Warehouse Capacity Utilization**
- **Current state**: Warehouse capacity 40-100 units (LocationGateway.java:19-28). Capacity check ensures sum <= maxCapacity (CreateWarehouseUseCase.java:79-86).
- **Problem**: Low utilization (stock << capacity) means fixed costs spread over fewer units.
- **Strategy**: 
  - Analyze utilization rate: `SUM(stock) / SUM(capacity)` per location
  - Consolidate underutilized warehouses: Archive warehouses with utilization <30%, redistribute stock to others
  - Right-size capacity: When replacing warehouse (ReplaceWarehouseUseCase), reduce capacity to 110% of average stock to reduce holding costs
- **Expected outcome**: 15-25% reduction in facility costs (rent, utilities). One-time migration cost for consolidation.
- **Implementation**: 
  - Query: `SELECT location, AVG(stock/capacity) FROM warehouses WHERE archivedAt IS NULL GROUP BY location`
  - Decision rule: If location avg utilization <40% and has >1 warehouse, consolidate to fewer warehouses
  - Risk: Stock surge during consolidation requires buffer capacity

**2. Inventory Optimization**
- **Current state**: Product entity has stock field (Product.java:25), no reorder point or safety stock logic.
- **Problem**: Excess inventory ties up capital; insufficient inventory causes stockouts.
- **Strategy**:
  - ABC analysis: Classify products by revenue contribution (20% of SKUs = 80% of revenue). Focus optimization on high-value items.
  - Just-in-time replenishment: For fast movers, reduce safety stock and increase order frequency.
  - Slow-mover liquidation: Products with low turnover (stock unchanged >90 days) → discount, return to supplier, or donate.
- **Expected outcome**: 10-20% reduction in inventory holding cost. Improved cash flow.
- **Implementation**:
  - Add `lastStockChangeAt` timestamp to Product entity
  - Scheduled job: Identify products with `stock > 0 AND lastStockChangeAt < NOW() - INTERVAL '90 days'`
  - Decision: Mark for clearance if holding cost > expected margin

**3. Location Strategy Rationalization**
- **Current state**: 8 locations, some allow 1 warehouse (TILBURG, HELMOND, EINDHOVEN, VETSBY), others 2-5 (ZWOLLE, AMSTERDAM).
- **Problem**: Multi-location network has redundancy costs. Single-location risk (disaster, strikes).
- **Strategy**:
  - Demand heatmap: Plot order delivery addresses. Cluster analysis.
  - Cost-to-serve model: Transportation cost from each location to each postal zone.
  - Network optimization: If 95% of orders delivered from ZWOLLE and AMSTERDAM locations, close VETSBY (remote, low volume assumption).
  - 2-3 primary fulfillment centers + 1 backup for redundancy.
- **Expected outcome**: 20-30% reduction in network costs. Improved delivery time (ship from closer warehouses).
- **Implementation**: 
  - Requires order data (not in current schema). Extend with `Order` entity: id, storeId, warehouseId, deliveryPostalCode, shippedAt.
  - Analysis: 3-month order history → origin warehouse and destination clustering.
  - Pilot: Redirect orders from VETSBY to AMSTERDAM for 1 month. Measure cost impact and delivery time.

**4. Labor Efficiency**
- **Current state**: No labor tracking in codebase. Assumed manual operations.
- **Problem**: Inefficient pick paths, idle time, overstaffing during low-volume hours.
- **Strategy**:
  - Wave picking: Batch orders by warehouse zone. Pick all orders in zone A before moving to zone B. Reduces travel time.
  - Dynamic staffing: Forecast daily order volume (time series model). Schedule labor accordingly. Part-time staff during peaks.
  - Automation: Consider pick-to-light systems, autonomous mobile robots (AMRs) for high-volume warehouses (capacity 100, ZWOLLE-001, AMSTERDAM-002).
- **Expected outcome**: 15-25% labor cost reduction. Order fulfillment time reduced by 20%.
- **Implementation**:
  - Instrument warehouse operations: Track pick time per order, travel distance.
  - WMS integration: Extend system with PickTask entity: orderId, warehouseId, productId, pickStartedAt, pickCompletedAt.
  - Analysis: Heatmap of pick locations. Reorganize popular products to front of warehouse.

**5. Transportation Optimization**
- **Current state**: No shipment data in schema.
- **Problem**: Individual small shipments cost more per-unit than consolidated bulk shipments.
- **Strategy**:
  - Shipment consolidation: Hold orders 2-4 hours to batch shipments to same postal zone.
  - Carrier negotiation: Analyze shipment volume per carrier. Negotiate volume discounts.
  - Zone skipping: Bypass regional carrier hubs, ship directly to destination postal facility for high-volume destinations.
- **Expected outcome**: 10-15% transportation cost reduction. Delivery time increased by 0.5 days (acceptable if SLA allows).
- **Implementation**:
  - Add Shipment entity: id, carrierCode, originWarehouseId, destinationPostalCode, weight, cost, shippedAt.
  - Analysis: `SELECT destinationPostalCode, COUNT(*), AVG(cost) FROM shipments WHERE shippedAt > NOW() - INTERVAL '30 days' GROUP BY destinationPostalCode ORDER BY COUNT DESC`
  - Decision: If >50 shipments/week to same postal zone, negotiate dedicated route with carrier.

**6. Warehouse Replacement Efficiency**
- **Current state**: ReplaceWarehouseUseCase (lines 36-120). Stock must match exactly (lines 53-55).
- **Problem**: Replacement forces operational freeze (no stock changes during migration). Costly downtime.
- **Strategy**:
  - Gradual migration: Allow stock mismatch tolerance (e.g., ±5%). Ship remaining stock after replacement.
  - Automate replacement: Scheduled during low-volume hours (e.g., 2-4 AM). Minimize human intervention.
- **Expected outcome**: Reduce replacement downtime from 4 hours to <30 minutes. Avoid lost sales during migration.
- **Implementation**:
  - Relax validation at ReplaceWarehouseUseCase.java:53-55: Allow `Math.abs(existingWarehouse.stock() - newWarehouse.stock()) <= TOLERANCE`
  - Add `StockReconciliationTask` to handle residual stock post-replacement.

**Prioritization Framework:**

1. **Impact vs. Effort Matrix**:
   - Quick wins (High impact, Low effort): Capacity utilization analysis (1-2 weeks)
   - Strategic (High impact, High effort): Location rationalization (6-12 months)
   - Fill-ins (Low impact, Low effort): Automation small tasks (2-4 weeks)
   - Avoid (Low impact, High effort): Custom WMS development without proven ROI

2. **Prioritization Criteria**:
   - Financial impact: Annual cost savings
   - Risk: Operational disruption during implementation
   - Dependencies: Does it require new data sources or system integrations?
   - Timeline: Can it deliver value in <6 months?

3. **Recommended Order**:
   - **Phase 1 (Months 1-3)**: Capacity utilization + inventory ABC analysis. Data already exists in system. Low risk.
   - **Phase 2 (Months 4-6)**: Labor efficiency instrumentation. Extend schema with PickTask, analyze pick patterns.
   - **Phase 3 (Months 7-12)**: Transportation optimization + location strategy. Requires order data collection (Phase 1-2). Higher complexity.
   - **Phase 4 (Year 2+)**: Automation (AMRs, pick-to-light). Capital intensive, requires proven ROI from earlier phases.

**Implementation Approach:**

1. **Baseline measurement**: For each strategy, establish current-state metrics (e.g., labor cost per order, utilization rate). Measure for 1 month.
2. **Hypothesis**: "Consolidating warehouses at ZWOLLE location from 3 to 2 will reduce facility costs by €50k/year with <5% impact on delivery time."
3. **Pilot**: Test on one location/warehouse. Run 1-2 months. Compare metrics.
4. **Rollout**: If pilot successful (cost reduced, SLA maintained), scale to other locations.
5. **Monitor**: Dashboard with KPIs (cost per order, utilization rate, labor efficiency). Alert if metrics degrade.
6. **Iterate**: Revisit optimization every quarter. Adjust as business grows or changes.

**Expected Outcomes Summary**:
- **Cost reduction**: 20-35% total fulfillment cost reduction over 18 months (combination of strategies).
- **Service level**: Maintain or improve (consolidation improves inventory availability; labor efficiency reduces fulfillment time).
- **Capital efficiency**: Free up €500k-1M in inventory, redeploy to growth initiatives.
- **Scalability**: Optimized operations can handle 50% order volume increase without proportional cost increase.

## Scenario 3: Integration with Financial Systems
**Situation**: The Cost Control Tool needs to integrate with existing financial systems to ensure accurate and timely cost data. The integration should support real-time data synchronization and reporting.

**Task**: Discuss the importance of integrating the Cost Control Tool with financial systems. What benefits the company would have from that and how would you ensure seamless integration and data synchronization?

**Questions you may have and considerations:**

**Key Questions:**
1. Which financial system? SAP, Oracle Financials, NetSuite, QuickBooks, or custom ERP?
2. Integration pattern: Real-time API calls, batch ETL (nightly), event-driven (message queue), or database replication?
3. Data ownership: Is cost control system source of truth for operational costs, or is it consuming financial data?
4. Reconciliation frequency: Daily, weekly, monthly? Finance month-end close requirements?
5. Compliance requirements: SOX, IFRS, GAAP reporting standards? Audit trail needed?
6. Transaction volume: 100 cost entries/day or 100k? Impacts architecture choice (sync vs. async).
7. Latency tolerance: Finance team needs cost data within minutes (real-time) or hours (batch acceptable)?
8. Failure handling: If financial system down, does cost control system queue transactions or block operations?

**Importance of Integration:**

**1. Single Source of Truth**
- **Problem**: Operational system (this codebase) tracks warehouse capacity, stock. Financial system tracks costs, revenue, P&L. Disconnected = data silos, manual reconciliation, errors.
- **Solution**: Bidirectional integration. Warehouse events → cost entries in financial system. Budget data from financial system → cost control tool for variance analysis.
- **Benefit**: Eliminate manual data entry. Reduce reconciliation errors from 5-10% to <0.5%. Finance team trust operational data.

**2. Real-time Cost Visibility**
- **Problem**: Finance discovers cost overrun 30 days after month-end close. Too late to correct.
- **Solution**: Real-time cost allocation. When warehouse replace operation occurs (ReplaceWarehouseUseCase), trigger cost reallocation immediately in financial system.
- **Benefit**: Operations and finance see same numbers simultaneously. Enable proactive cost management (alert if warehouse exceeds budget mid-month).

**3. Automated Accruals**
- **Problem**: Transportation invoice arrives 2 weeks after shipment. Manual accrual estimates prone to errors.
- **Solution**: Cost control system publishes ShipmentEvent with estimated cost. Financial system creates accrual. When actual invoice arrives, reversal + actual posting.
- **Benefit**: Month-end close faster (no waiting for stragglers). Accurate P&L even with invoice delays.

**4. Audit Trail and Compliance**
- **Problem**: Auditors require proof that inventory valuation in financial statements matches operational stock.
- **Solution**: Integration logs every stock change (Product.stock update) → cost of goods sold (COGS) entry in financial system. Immutable audit trail with timestamps and user IDs.
- **Benefit**: Pass audits faster. Meet SOX compliance (segregation of duties: operations team can't manipulate financial entries directly).

**5. Budgeting and Forecasting Integration**
- **Problem**: Budget created in financial system (€10M fulfillment cost/year). Operations team can't see it → can't manage to it.
- **Solution**: Financial system publishes BudgetAllocation event (e.g., ZWOLLE warehouses allocated €2M for Q1). Cost control tool displays budget vs. actual on dashboard.
- **Benefit**: Operations team accountable. Early warning if trending over budget (e.g., labor cost +20% in January → corrective action before Q1 ends).

**Benefits to Company:**

1. **Faster Month-End Close**: From 10 days to 3-5 days. Automated data sync eliminates manual journal entries.
2. **Cost Accuracy**: ±2% variance vs. ±10% with manual processes. Better investment decisions based on reliable data.
3. **Operational Agility**: Operations team sees financial impact of decisions in real-time. Example: "Replacing warehouse at AMSTERDAM-001 will increase depreciation by €5k/month. Proceed?" Decision made with full context.
4. **Compliance Confidence**: Audit trail meets regulatory standards. Reduce external audit fees (fewer findings).
5. **Scalability**: Manual processes don't scale. 10x business growth requires 2x finance headcount with automation vs. 10x without.
6. **Strategic Insights**: Integrated data enables analytics. Example: "Which location has lowest cost per order? Expand capacity there." Can't answer this without integrated operational + financial data.

**Integration Architecture:**

**Pattern 1: Event-Driven (Recommended)**

```
Cost Control System → Kafka/RabbitMQ → Financial System
```

**Flow:**
1. ArchiveWarehouseUseCase (line 43) sets `archivedAt`. 
2. After persist, publish `WarehouseArchivedEvent` to message queue: `{businessUnitCode, location, archivedAt, finalCapacity, finalStock}`
3. Financial system consumes event, creates journal entry: Debit: Cost of Goods Sold, Credit: Inventory (for stock write-off if any)
4. Financial system acknowledges. If no ack within 30s, retry with exponential backoff.

**Pros:**
- Loose coupling: Cost control system doesn't depend on financial system availability
- Async: Fast response time for warehouse operations (don't block on financial system call)
- Scalability: Queue buffers traffic spikes
- Audit: Message queue logs all events (Kafka retention 30 days)

**Cons:**
- Eventual consistency: Financial data lags operational data by seconds/minutes
- Complexity: Need message broker infrastructure

**Pattern 2: Synchronous API (For Critical Operations)**

```
ReplaceWarehouseUseCase → REST call → Financial System → Return success/failure
```

**Flow:**
1. ReplaceWarehouseUseCase (line 120) persists new warehouse
2. Immediately call financial system API: `POST /api/cost-entries` with warehouse replacement cost allocation
3. If 200 OK, commit transaction. If 4xx/5xx, rollback warehouse replacement, return error to user.

**Pros:**
- Strong consistency: Operations and financial data always in sync
- Immediate failure feedback: User knows if financial system rejected entry

**Cons:**
- Tight coupling: Warehouse operations fail if financial system down (downtime risk)
- Slow: Warehouse replacement latency increases by financial API latency (100-300ms)

**Recommendation**: Hybrid approach.
- **Critical financial operations** (cost adjustments, budget allocations): Synchronous API with circuit breaker (fail fast after 3 consecutive failures).
- **High-volume operational events** (stock changes, shipments): Asynchronous event stream.

**Data Synchronization Strategy:**

**1. Schema Mapping**
- Cost Control: `Warehouse(businessUnitCode, location, capacity, stock, archivedAt)`
- Financial System: `CostCenter(code, description, budget, actual, lastUpdatedAt)`
- Mapping: `businessUnitCode → CostCenter.code`, `location → CostCenter.description`

**2. Master Data Sync**
- Initial load: Bulk export all warehouses to financial system on integration go-live. Script in src/main/resources/import-scripts/sync-to-finance.sql.
- Incremental: Only sync changes after go-live (event-driven).

**3. Idempotency**
- Financial system API must be idempotent. If WarehouseArchivedEvent redelivered (network retry), don't create duplicate cost entry.
- Solution: Include `idempotencyKey` (UUID) in event. Financial system checks key before processing.

**4. Reconciliation**
- Automated: Nightly job compares sum of all warehouse capacities in cost control vs. sum of cost center budgets in financial system. Alert if mismatch >1%.
- Manual: Monthly report for finance team. List discrepancies (e.g., warehouse exists in cost control but not in financial system).

**5. Error Handling**
- Dead Letter Queue (DLQ): If financial system rejects event 3 times, move to DLQ for manual investigation.
- Alerting: Slack/email alert if >10 messages in DLQ (indicates integration broken).
- Retry: Exponential backoff: 1s, 2s, 4s, 8s, 16s, then DLQ.

**6. Data Consistency Patterns**

**Pattern A: Outbox Pattern** (For strong consistency without distributed transactions)
- Cost control system uses local PostgreSQL transaction:
  - Insert warehouse record
  - Insert event record in `outbox` table (same transaction)
- Separate process polls `outbox` table, publishes events to Kafka, marks as published.
- Guarantees: If warehouse persisted, event will eventually publish (no lost events).

**Pattern B: Saga Pattern** (For complex multi-step operations)
- Example: Create warehouse → allocate budget in financial system → update cost control with budget ID.
- Saga coordinator orchestrates steps. If any step fails, compensating transactions reverse prior steps.
- Use case: Warehouse creation + budget allocation must succeed together or both rollback.

**Implementation Roadmap:**

**Phase 1: Foundation (Months 1-2)**
- Design integration schema: Map cost control entities to financial system chart of accounts.
- Set up message broker (Kafka or RabbitMQ) with 3 topics: `warehouse-events`, `product-events`, `cost-events`.
- Implement outbox pattern in cost control system (extend entities with outbox table).

**Phase 2: Pilot (Month 3)**
- Integrate one warehouse operation: ArchiveWarehouse. When archived, publish event, financial system creates cost center closure entry.
- Test with one location (TILBURG-001, simplest: max 1 warehouse). Verify data sync.
- Run parallel for 1 month: Manual entries + automated sync. Compare results.

**Phase 3: Rollout (Months 4-5)**
- Extend to all warehouse operations: Create, Replace, Update.
- Extend to product cost changes (Product.price update → COGS recalculation).
- Automated reconciliation job (nightly).

**Phase 4: Bidirectional Sync (Month 6)**
- Financial system publishes budget data → cost control system consumes → displays on dashboard.
- Cost variance alerts: If warehouse cost >10% over budget, trigger workflow in cost control system (operations manager approval required for further spending).

**Phase 5: Advanced Analytics (Months 7-12)**
- Data warehouse: Replicate operational and financial data to analytics DB (Snowflake, BigQuery).
- BI dashboards: Cost per order, cost per warehouse, budget variance trends.
- Predictive analytics: Forecast cost overruns based on current trends.

**Monitoring and Observability:**

1. **Integration Health Dashboard**:
   - Message queue depth (alert if >1000 unprocessed messages)
   - Event processing latency (P95, P99)
   - Financial API error rate (target: <0.1%)
   - Reconciliation discrepancies count

2. **Business Metrics**:
   - Time-to-sync: Average delay from warehouse operation to financial system update (target: <5 minutes)
   - Reconciliation pass rate: % of nightly reconciliations with zero discrepancies (target: >99%)
   - Month-end close time: Days to close financial books (target: 3-5 days)

3. **Alerting**:
   - Critical: Integration down >15 minutes → Page on-call engineer
   - High: Reconciliation failure → Slack alert to finance team
   - Medium: Message queue depth >500 → Email to ops team

**Risk Mitigation:**

1. **Financial System Downtime**: Cost control system continues operating. Events queued. When financial system recovers, process backlog.
2. **Data Corruption**: Immutable event log. If bad data detected, replay events from known good timestamp.
3. **Regulatory Change**: Schema versioning. If financial system changes API, support both old and new versions during transition.
4. **Scalability**: Message queue partitioned by location (8 partitions for 8 locations). Parallel processing scales with warehouse count.

**Success Criteria:**

- Month-end close time reduced by >40%
- Cost reconciliation discrepancies <0.5% of total
- Finance team satisfaction score >8/10 (survey)
- Zero unplanned integration downtime in first 6 months post-launch
- 100% of warehouse operations automatically synced to financial system within 5 minutes

## Scenario 4: Budgeting and Forecasting
**Situation**: The company needs to develop budgeting and forecasting capabilities for its fulfillment operations. The goal is to predict future costs and allocate resources effectively.

**Task**: Discuss the importance of budgeting and forecasting in fulfillment operations and what would you take into account designing a system to support accurate budgeting and forecasting?

**Questions you may have and considerations:**

**Key Questions:**
1. Time horizon? Short-term (weekly, monthly), mid-term (quarterly), or long-term (annual, 3-year strategic plan)?
2. Granularity? Per-warehouse, per-location (8 locations), per-product category, or company-wide?
3. Historical data depth? How many years of historical cost data available? Current codebase has `createdAt` (Warehouse.java:16) but no cost tracking yet.
4. Business cycles? Seasonality (holiday peaks), promotions (Black Friday), new market launches?
5. Growth assumptions? Conservative (5% YoY), moderate (15% YoY), aggressive (50% YoY)? Impacts capacity planning.
6. Variable vs. fixed cost ratio? Labor scales with volume; rent is fixed. Different forecasting models for each.
7. External factors? Fuel prices (transportation cost), minimum wage increases (labor cost), inflation rates?
8. Accuracy targets? ±5% variance acceptable or need ±2% precision for investor commitments?
9. Scenario planning? Best-case, base-case, worst-case scenarios? Monte Carlo simulation?
10. Organizational buy-in? Do operational managers participate in budget creation (bottom-up) or finance dictates (top-down)?

**Importance of Budgeting and Forecasting:**

**1. Resource Allocation**
- **Problem**: ZWOLLE-001 location allows max 5 warehouses (LocationGateway.java:19). Should we build 5th warehouse now or wait? Without forecast, over-invest (idle capacity) or under-invest (lost sales).
- **Solution**: Forecast demand growth. If forecast shows 20% stock increase in ZWOLLE next quarter, trigger capacity expansion project now (3-month lead time for new warehouse).
- **Benefit**: Right-size capacity. Avoid rush costs (expedited construction) or opportunity costs (lost sales due to stock-outs).

**2. Cost Control**
- **Problem**: No budget = no accountability. Operations team overspends, finance surprised at month-end.
- **Solution**: Allocate €2M fulfillment budget across 8 locations. Each warehouse manager responsible for staying within allocated budget.
- **Benefit**: Cost discipline. If AMSTERDAM-001 trending +15% over budget mid-quarter, trigger corrective action (reduce overtime, optimize carrier mix).

**3. Strategic Planning**
- **Problem**: CEO asks "Can we expand to 2 new markets next year?" Finance can't answer without cost forecast.
- **Solution**: Forecast incremental costs: 2 new locations × 2 warehouses × €500k setup + €200k/year operating cost = €1.4M first year, €800k recurring.
- **Benefit**: Data-driven strategy. Prioritize market expansion vs. other investments (e.g., automation).

**4. Cash Flow Management**
- **Problem**: Large seasonal spike (Q4 holidays). Need to hire 100 temp workers, rent overflow warehouse space. Without forecast, scramble for cash.
- **Solution**: Forecast Q4 cash outflows (payroll, rent deposits) in Q2. Arrange credit line or delay non-critical capex.
- **Benefit**: Avoid liquidity crunch. Negotiate better rates (early commitment vs. last-minute panic).

**5. Performance Management**
- **Problem**: Warehouse manager at TILBURG-001 reduced cost by 10%. Is that good? Can't tell without comparing to budget and peers.
- **Solution**: Budget variance report: TILBURG-001 actual €180k vs. budget €200k = €20k favorable. HELMOND-001 actual €220k vs. budget €200k = €20k unfavorable.
- **Benefit**: Identify top performers (best practices sharing) and underperformers (coaching or intervention).

**System Design Considerations:**

**1. Data Foundation**

**Historical Data Requirements:**
- Minimum 2 years of historical data (capture seasonality, year-over-year trends).
- Granularity: Daily warehouse snapshots (stock, capacity utilization), weekly labor hours, monthly cost entries.

**Schema Design:**
```sql
-- Current: Warehouse(businessUnitCode, location, capacity, stock, createdAt, archivedAt)
-- Extend with historical cost tracking:

CREATE TABLE warehouse_cost_snapshot (
  id BIGSERIAL PRIMARY KEY,
  business_unit_code VARCHAR(50) NOT NULL,
  snapshot_date DATE NOT NULL,
  labor_cost DECIMAL(12,2),
  inventory_holding_cost DECIMAL(12,2),
  transportation_cost DECIMAL(12,2),
  overhead_cost DECIMAL(12,2),
  total_cost DECIMAL(12,2),
  stock_at_snapshot INT,
  capacity_utilization_pct DECIMAL(5,2),
  UNIQUE (business_unit_code, snapshot_date)
);

CREATE TABLE budget_allocation (
  id BIGSERIAL PRIMARY KEY,
  entity_type VARCHAR(20) NOT NULL, -- 'WAREHOUSE', 'LOCATION', 'COMPANY'
  entity_id VARCHAR(50) NOT NULL, -- businessUnitCode or location
  fiscal_period DATE NOT NULL, -- '2027-Q1', '2027-Q2'
  cost_category VARCHAR(50), -- 'LABOR', 'TRANSPORTATION', 'OVERHEAD', null = total
  budgeted_amount DECIMAL(12,2) NOT NULL,
  created_at TIMESTAMP DEFAULT NOW(),
  created_by VARCHAR(100) -- user who set budget
);

CREATE TABLE cost_forecast (
  id BIGSERIAL PRIMARY KEY,
  entity_type VARCHAR(20) NOT NULL,
  entity_id VARCHAR(50) NOT NULL,
  forecast_period DATE NOT NULL, -- future date
  cost_category VARCHAR(50),
  forecasted_amount DECIMAL(12,2) NOT NULL,
  confidence_interval_lower DECIMAL(12,2), -- 90% confidence: lower bound
  confidence_interval_upper DECIMAL(12,2), -- 90% confidence: upper bound
  model_version VARCHAR(50), -- 'ARIMA_v1', 'ML_ENSEMBLE_v2'
  generated_at TIMESTAMP DEFAULT NOW()
);
```

**2. Forecasting Models**

**Model Selection by Cost Type:**

**A. Labor Cost (Variable, High Volume)**
- **Model**: Time series (ARIMA, Prophet) or regression (linear, XGBoost).
- **Features**: Historical labor hours, order volume, day of week, month, holidays, warehouse capacity utilization.
- **Training**: 2 years historical data. Retrain monthly.
- **Validation**: Backtest on last 3 months. MAPE (Mean Absolute Percentage Error) <10%.
- **Implementation**: Python script (src/main/python/forecast_labor_cost.py) scheduled via cron, writes to cost_forecast table.

**B. Transportation Cost (Variable, External Factors)**
- **Model**: Regression with external variables (fuel price index, carrier rate cards).
- **Features**: Shipment count, weight, destination zones, fuel price (fetch from external API), historical carrier rates.
- **Training**: 2 years historical + current fuel price data.
- **Validation**: RMSE (Root Mean Squared Error) on test set.
- **Implementation**: Integrate with fuel price API (e.g., EIA petroleum data). Daily refresh.

**C. Overhead Cost (Fixed, Predictable)**
- **Model**: Simple growth rate or linear trend.
- **Features**: Prior year overhead, inflation rate, planned facility expansions.
- **Training**: Not ML-based; business rule (e.g., rent escalates 3%/year per lease contract).
- **Implementation**: Manual entry in budget_allocation table. Finance team updates annually.

**D. Inventory Holding Cost (Semi-Variable)**
- **Model**: Average inventory value × holding cost rate (12-15% annually).
- **Features**: Forecasted average stock (from demand forecast), product cost, warehouse days-on-hand.
- **Training**: Not forecasted independently; derived from demand forecast.
- **Implementation**: Formula: `forecasted_inventory_value * 0.125 / 12` (monthly holding cost).

**3. Budgeting Process**

**Bottom-Up (Recommended for Operational Accuracy):**
1. **Q4 prior year**: Finance sets company-wide target (e.g., "fulfillment cost = 8% of revenue"). Revenue forecast: €100M → fulfillment budget €8M.
2. **Location managers** (8 locations) submit budget requests:
   - ZWOLLE: €2.5M (high volume, 5 warehouses)
   - AMSTERDAM: €2M (4 warehouses)
   - TILBURG, HELMOND, EINDHOVEN: €800k each (1 warehouse each)
   - VETSBY: €600k (1 warehouse, remote)
   - Total requested: €9.1M (over target by €1.1M)
3. **Budget negotiation**: Finance reviews. VETSBY over-budget? Consolidate to AMSTERDAM warehouse?
4. **Approval**: Executive committee approves final allocation. Lock in budget_allocation table.
5. **Q1 execution**: Track actual vs. budget monthly. Alert if variance >±10%.

**Top-Down (Faster, Less Buy-in):**
1. Finance dictates allocation based on historical % of total (e.g., ZWOLLE always 30% of budget → €2.4M).
2. Push down to location managers. No negotiation.
3. Risk: Managers not committed to budget they didn't create. Gaming behavior.

**Hybrid (Best of Both):**
1. Finance sets envelope (€8M total).
2. Location managers submit detailed plans (bottom-up).
3. Finance allocates iteratively: Fully fund high-ROI locations, constrain low-ROI locations.

**4. Forecast Generation Pipeline**

**Weekly Forecast Refresh:**
```
1. Data Ingestion: Extract last 7 days of cost_snapshot, warehouse operations (create/replace/archive), product stock changes.
2. Feature Engineering: Calculate utilization rates, order volume trends, seasonal indices.
3. Model Execution: Run ARIMA for labor cost, regression for transportation cost.
4. Output: Write to cost_forecast table. Generate 12-week rolling forecast.
5. Validation: Compare forecast vs. actual from prior week. If error >15%, alert data team (model drift).
6. API: Expose forecast via REST endpoint: GET /api/forecasts?entityId=ZWOLLE-001&period=2027-Q2
```

**Quarterly Budget Reforecast:**
```
1. Month 1 of quarter: Review prior quarter actuals. 
2. Adjust assumptions (e.g., fuel price spiked +20%, update transportation forecast).
3. Reforecast remaining 3 quarters.
4. If material variance (>10% from annual budget), escalate to CFO for decision (revise budget or find offsets).
```

**5. Variance Analysis**

**Automated Alerting:**
```sql
-- Daily job: Check actual vs. budget
SELECT 
  b.entity_id,
  b.cost_category,
  b.budgeted_amount,
  SUM(cs.total_cost) AS actual_to_date,
  (SUM(cs.total_cost) / b.budgeted_amount - 1) * 100 AS variance_pct
FROM budget_allocation b
JOIN warehouse_cost_snapshot cs 
  ON b.entity_id = cs.business_unit_code
  AND cs.snapshot_date BETWEEN '2027-Q1-start' AND CURRENT_DATE
WHERE b.fiscal_period = '2027-Q1'
GROUP BY b.entity_id, b.cost_category, b.budgeted_amount
HAVING ABS((SUM(cs.total_cost) / b.budgeted_amount - 1) * 100) > 10;

-- If result rows > 0, trigger alert to location manager
```

**Root Cause Categorization:**
- **Volume variance**: Actual orders +20% → labor cost +15%. Favorable if revenue grew.
- **Rate variance**: Labor hourly rate increased (minimum wage law) → cost +10%. Unfavorable, need process improvement to offset.
- **Efficiency variance**: Completed same orders with 10% fewer labor hours → cost -10%. Favorable, recognize team.

**6. Scenario Planning**

**Use Case: New Market Expansion**
- **Scenario A (Optimistic)**: New location demand = 200 orders/day from day 1. Need 2 warehouses (capacity 100 each). Cost: €1.2M/year.
- **Scenario B (Base)**: Ramp-up 50 orders/day month 1, 100 by month 6. Start with 1 warehouse, add 2nd in month 7. Cost: €800k year 1.
- **Scenario C (Pessimistic)**: Demand only 30 orders/day. 1 warehouse at 60% utilization. Cost: €600k/year.

**Decision Rule**: If NPV (Net Present Value) positive in Scenario C (worst case), proceed. If only positive in Scenario A, too risky.

**7. Integration with Operational System**

**Triggers for Budget Re-evaluation:**
1. **Warehouse Replace**: ReplaceWarehouseUseCase (line 120) persists new warehouse. If capacity increased by >20%, trigger budget recalculation (larger facility → higher rent/utilities).
2. **Stock Surge**: Product.stock increases by >50% system-wide. Forecast inventory holding cost increase. Alert finance if exceeding quarterly budget.
3. **Location Addition**: If new location added to LocationGateway (currently 8), automatically create budget_allocation row with estimated cost based on comparable location (e.g., new ROTTERDAM-001 similar to AMSTERDAM-001).

**Dashboard for Operations Managers:**
- Current month cost: €180k actual vs. €200k budget (10% under)
- Forecast for month-end: €195k (on track)
- YTD performance: €540k actual vs. €600k budget (10% favorable)
- Top cost drivers: Labor 60%, transportation 25%, overhead 15%
- Actionable insight: "Labor efficiency improved 8% vs. prior quarter. Continue current practices."

**8. Organizational and Process Design**

**Roles:**
- **FP&A Team**: Owns budget model, runs forecasts, publishes monthly variance reports.
- **Location Managers**: Accountable for staying within budget. Submit mitigation plans if over-budget.
- **Data Team**: Maintains forecast models, monitors accuracy, retrains as needed.
- **Finance Systems Admin**: Manages budget_allocation and cost_forecast tables, API access.

**Cadence:**
- **Weekly**: Auto-generated forecast refresh. Data team reviews accuracy.
- **Monthly**: Variance analysis. Finance publishes report to location managers. Review meeting if >10% variance.
- **Quarterly**: Reforecast remaining periods. Adjust budget if material change (CFO approval required).
- **Annually**: Budget planning cycle (Q4 prior year). Strategic assumptions reviewed.

**9. Technology Stack**

**Current System**: Java 17, Quarkus, PostgreSQL (pom.xml:12, 43).

**Extensions:**
- **Forecasting Engine**: Python microservice (Flask/FastAPI) with scikit-learn, Prophet, XGBoost. Deployed as separate service, communicates via REST API.
- **Data Warehouse**: Replicate warehouse_cost_snapshot to Snowflake or BigQuery for analytics. Use dbt for data transformations (cleaning, aggregation).
- **BI Dashboard**: Metabase, Looker, or Tableau. Connect to data warehouse. Build budget variance, forecast accuracy dashboards.
- **Workflow Engine**: Airflow or Prefect. Schedule forecast refresh, variance alerts, budget reports.

**API Design:**
```
POST /api/budgets
  Body: {entityType: "WAREHOUSE", entityId: "ZWOLLE-001", fiscalPeriod: "2027-Q1", costCategory: "LABOR", budgetedAmount: 500000}
  Response: {id: 123, status: "APPROVED"}

GET /api/forecasts?entityId=ZWOLLE-001&period=2027-Q2
  Response: {forecastedAmount: 525000, confidenceIntervalLower: 500000, confidenceIntervalUpper: 550000, generatedAt: "2027-01-15T08:00:00Z"}

GET /api/variances?fiscalPeriod=2027-Q1&threshold=10
  Response: [{entityId: "HELMOND-001", budgeted: 200000, actual: 220000, variancePct: 10}, ...]
```

**10. Success Metrics**

- **Forecast Accuracy**: MAPE <10% for 1-month ahead forecast, <15% for 3-month ahead.
- **Budget Variance**: 80% of warehouses within ±5% of budget monthly.
- **Strategic Decisions**: 100% of capacity expansion decisions supported by forecast model (no "gut feel" decisions).
- **Time Savings**: Budget cycle time reduced from 8 weeks to 4 weeks (automation).
- **User Adoption**: 90% of location managers log into budget dashboard weekly.

**Conclusion**: Budgeting and forecasting are critical for proactive cost management, resource allocation, and strategic planning. System must balance accuracy (data-driven models) with simplicity (usable by non-technical managers). Start with simple models (linear trends for fixed costs, regression for variable costs), iterate to advanced ML as data quality and org maturity improve.

## Scenario 5: Cost Control in Warehouse Replacement
**Situation**: The company is planning to replace an existing Warehouse with a new one. The new Warehouse will reuse the Business Unit Code of the old Warehouse. The old Warehouse will be archived, but its cost history must be preserved.

**Task**: Discuss the cost control aspects of replacing a Warehouse. Why is it important to preserve cost history and how this relates to keeping the new Warehouse operation within budget?

**Questions you may have and considerations:**

**Key Questions:**
1. Why reuse businessUnitCode? Legacy system dependencies? Financial reporting continuity? Historical P&L comparisons?
2. What triggers replacement? Lease expiration, capacity change, location optimization, facility deterioration?
3. Downtime during replacement? Stock frozen (ReplaceWarehouseUseCase.java:53-55 enforces exact stock match). Hours or days?
4. Cost attribution cutoff? Old warehouse costs stop accruing when? At `archivedAt` timestamp or replacement completion?
5. Capital vs. operating expense? New warehouse setup (CapEx) vs. ongoing operations (OpEx). Different budget pools?
6. Historical queries? "What was total cost of ZWOLLE-001 warehouse from 2020-2027?" Must span old and new instances.
7. Depreciation? If old warehouse had equipment (forklifts, racking), does it transfer to new warehouse or write off?
8. Benchmarking? Compare new warehouse cost/unit to old warehouse cost/unit. Replacement should improve efficiency.

**Cost Control Aspects:**

**1. Cost History Continuity**

**Current Implementation**:
```java
// ReplaceWarehouseUseCase.java:66-68
Warehouse newWarehouse = Warehouse.builder()
  .businessUnitCode(existingWarehouse.businessUnitCode()) // PRESERVED
  .createdAt(existingWarehouse.createdAt()) // PRESERVED
  .archivedAt(null) // NEW: reset to active
```

**Why This Matters**:
- **Financial reporting**: Income statement line "ZWOLLE-001 warehouse cost" must show continuous history 2020-2027, even though physical facility changed in 2025.
- **Trend analysis**: Finance asks "Is ZWOLLE-001 cost increasing?" Can't answer if replacement creates new ID (no continuity).
- **Budget allocation**: 2027 budget for ZWOLLE-001 based on 2026 actuals. If replacement happens mid-2026, need full-year 2026 cost across both old and new facilities.

**Problem**: Current schema (Warehouse.java:1-30) has no cost fields. If we add cost tracking, how to query cost history across replacement events?

**Solution**:
```sql
-- Option A: Time-series cost table with businessUnitCode + timestamp
SELECT 
  business_unit_code,
  SUM(total_cost) AS total_cost_2026
FROM warehouse_cost_snapshot
WHERE business_unit_code = 'ZWOLLE-001'
  AND snapshot_date BETWEEN '2026-01-01' AND '2026-12-31'
GROUP BY business_unit_code;

-- This works because businessUnitCode is preserved across replacement
-- Query doesn't care that physical warehouse changed mid-year

-- Option B: Join through replacement history (if businessUnitCode changes)
CREATE TABLE warehouse_replacement_history (
  old_warehouse_id BIGINT,
  new_warehouse_id BIGINT,
  replaced_at TIMESTAMP,
  PRIMARY KEY (old_warehouse_id, new_warehouse_id)
);

-- Query: Link old and new via replacement chain
-- More complex, only needed if businessUnitCode NOT preserved
```

**Recommendation**: Current design (preserving businessUnitCode) is correct. Simplifies cost queries. No need for replacement_history table.

**2. Cost Attribution Cutoff**

**Scenario**: Old warehouse archived Jan 15, 2027 at 14:30. New warehouse created same timestamp (replacement is atomic operation, lines 36-120).

**Question**: Labor hours worked Jan 15, 08:00-14:00 (before replacement). Which warehouse pays?

**Solution A: Cutoff at archivedAt timestamp (Precise)**
```sql
INSERT INTO warehouse_cost_entry (
  business_unit_code,
  cost_category,
  amount,
  effective_date,
  effective_timestamp
) VALUES (
  'ZWOLLE-001',
  'LABOR',
  2500.00,
  '2027-01-15',
  '2027-01-15 12:00:00' -- Midpoint of shift
);

-- Query: Which warehouse instance?
SELECT *
FROM warehouse w
WHERE w.business_unit_code = 'ZWOLLE-001'
  AND w.created_at <= '2027-01-15 12:00:00'
  AND (w.archived_at IS NULL OR w.archived_at > '2027-01-15 12:00:00');

-- Returns old warehouse (archived_at = 14:30 > 12:00)
```

**Solution B: Cutoff at business day boundary (Simple)**
- All costs for Jan 15 attributed to old warehouse.
- New warehouse costs start Jan 16.
- Easier for accounting (no intraday splits).
- Less precise but simpler.

**Recommendation**: Solution B for operational costs (labor, utilities). Solution A for capital costs (new warehouse setup cost starts at replacement timestamp).

**3. Budget Transfer**

**Problem**: Old warehouse had €200k remaining budget for 2027 Q1. Spent €150k before replacement (Jan 15). New warehouse needs budget for Jan 16-Mar 31.

**Options**:

**A. Transfer unused budget (€50k) to new warehouse**
```sql
-- Old warehouse budget entry
UPDATE budget_allocation
SET status = 'CLOSED',
    actual_spent = 150000,
    unused_amount = 50000,
    closed_at = '2027-01-15 14:30:00'
WHERE entity_id = 'ZWOLLE-001-OLD-INSTANCE-ID'
  AND fiscal_period = '2027-Q1';

-- New warehouse inherits unused budget
INSERT INTO budget_allocation (
  entity_type, entity_id, fiscal_period, 
  budgeted_amount, source
) VALUES (
  'WAREHOUSE', 'ZWOLLE-001', '2027-Q1',
  50000, 'TRANSFER_FROM_REPLACED_WAREHOUSE'
);
```

**B. Full budget reset (€200k) for new warehouse**
- Treats replacement as new facility.
- Risk: Double-counting (€200k old + €200k new = €400k for same businessUnitCode).

**C. Pro-rata budget allocation**
- Q1 = 90 days. Old warehouse operated 15 days (Jan 1-15). Budget: €200k × 15/90 = €33k.
- New warehouse operates 75 days (Jan 16-Mar 31). Budget: €200k × 75/90 = €167k.
- More accurate but complex.

**Recommendation**: Option A (transfer unused budget). Preserves budgetary control. New warehouse can't overspend just because it's "new."

**4. Performance Benchmarking**

**Use Case**: Did replacement improve cost efficiency?

**Metrics**:
1. **Cost per unit stored**: `total_cost / average_stock`
   - Old warehouse: €150k / 60 units (avg) = €2,500/unit
   - New warehouse: €50k / 70 units (avg) = €714/unit (only 2.5 months data, not comparable)
   - Wait full quarter for fair comparison.

2. **Cost per capacity**: `total_cost / capacity`
   - Old warehouse: €150k / 80 capacity = €1,875 per capacity unit
   - New warehouse: Capacity increased to 100 (ReplaceWarehouseUseCase allows capacity change, lines 101-103).
   - Target: €1,875 × (100/80) = €2,344 per capacity unit if efficiency unchanged.
   - If new warehouse achieves <€2,344, replacement delivered efficiency gains.

3. **Utilization rate improvement**: 
   - Old warehouse: 60 stock / 80 capacity = 75% utilization
   - New warehouse: 70 stock / 100 capacity = 70% utilization (worse!)
   - Question: Why increase capacity if stock only grew 10 units? Over-investment?
   - Answer: Forecast expects stock growth to 90 units by Q2. Right-sizing for future.

**Cost Control Insight**: Replacement must have business case. Expected cost reduction (better facility efficiency) or capacity expansion (revenue growth) must justify replacement cost and disruption.

**5. Preserving Historical Context for Budget Planning**

**Use Case**: Finance planning 2028 budget for ZWOLLE-001. Need 2027 actual cost as baseline.

**Without Cost History Preservation**:
- Old warehouse archived → costs forgotten.
- New warehouse only has 11.5 months of cost data (Jan 16-Dec 31, 2027).
- Annualized projection: `€650k × 12/11.5 = €678k` (inaccurate if first 2 weeks of Jan cost was high due to holiday aftermath).

**With Cost History Preservation**:
- Query: `SELECT SUM(total_cost) FROM warehouse_cost_snapshot WHERE business_unit_code = 'ZWOLLE-001' AND snapshot_date BETWEEN '2027-01-01' AND '2027-12-31'`
- Returns: €800k (€150k old warehouse + €650k new warehouse).
- More accurate baseline for 2028 budget.

**Formula**: `2028_budget = 2027_actual × (1 + inflation_rate + growth_rate) × adjustment_factors`
- Inflation: 3%
- Growth: 10% (business expansion)
- Adjustment: -5% (new warehouse more efficient)
- Result: €800k × 1.03 × 1.10 × 0.95 = €861k

**6. Audit and Compliance**

**Regulatory Requirement**: Auditors trace every dollar from bank account to cost center. 

**Audit Question**: "€150k expensed to ZWOLLE-001 warehouse in January 2027. That warehouse was archived Jan 15. Where did the money go?"

**Insufficient Answer**: "It was replaced. The warehouse no longer exists."

**Correct Answer**: 
- "ZWOLLE-001 businessUnitCode operated two facilities in Jan 2027. 
- Facility A (original): Jan 1-15. Cost: €150k. Archived Jan 15 at 14:30 (DbWarehouse.archivedAt='2027-01-15 14:30:00').
- Facility B (replacement): Jan 16-31. Cost: €50k. Active (DbWarehouse.archivedAt=null).
- Both facilities share businessUnitCode 'ZWOLLE-001' per business rule (ReplaceWarehouseUseCase.java:66).
- Total January cost: €200k. Traceable to bank transactions (payroll, rent checks)."

**Audit Trail Requirements**:
1. Immutable cost entries: Never UPDATE or DELETE. Only INSERT. If error, insert reversal entry.
2. Timestamps: Every cost entry has `recorded_at` (when entered into system) and `effective_date` (when cost incurred).
3. Linkage: Cost entry references businessUnitCode. Join to DbWarehouse to find which facility instance (via created_at and archived_at range).

**7. Variance Explanation**

**Scenario**: New warehouse cost in Feb = €250k. Budget = €200k. Variance = +25% (unfavorable).

**Potential Causes**:
1. **Replacement disruption**: Lost productivity during transition. Extra labor hours.
2. **New facility ramp-up**: Staff learning new layout. Temporary inefficiency.
3. **Hidden costs**: Old warehouse lease terminated early (penalty). One-time cost.
4. **Capital expenditure misclassified**: Setup costs (CapEx) accidentally coded as operating expense (OpEx).

**Cost Control Action**:
- If cause #1 or #2: Accept as temporary. Project return to budget by March.
- If cause #3: Move to separate "Replacement Cost" budget line. Don't penalize operational manager.
- If cause #4: Reclass entries. Correct P&L.

**Importance of Preserved History**: Compare Feb cost to same period last year (old warehouse). Normalize for growth. If Feb 2027 cost >Feb 2026 cost by >15%, investigate.

**8. Keeping New Warehouse Within Budget**

**Preventive Controls**:

1. **Pre-Replacement Budget Approval**: 
   - Require business case: "Replacement will cost €100k (setup) but save €50k/year (operating). Payback = 2 years."
   - CFO approves before ReplaceWarehouseUseCase executes.
   - Implementation: Add `approvalRequired` flag to warehouse replacement API. Block if approval_id not provided.

2. **Historical Baseline**:
   - New warehouse budget = old warehouse average cost × adjustment factor.
   - Example: Old warehouse avg €200k/month. New warehouse 25% larger capacity. Budget = €200k × 1.15 (not 1.25; expect 10% efficiency gain from modern facility) = €230k/month.

3. **Staged Rollout**:
   - Don't transfer all stock on day 1. Move 50% first week, 50% second week.
   - Monitor cost daily. If cost spike detected, pause migration.
   - Current implementation (stock must match exactly, line 53-55) prevents this. Consider relaxing for large warehouses.

4. **Cost Allocation Accuracy**:
   - Shared costs (management, IT) previously allocated across old warehouse.
   - After replacement, allocation denominator changes (more/less capacity).
   - Recalculate allocation percentages to avoid cost shift surprises.

**Detective Controls**:

1. **Daily Cost Tracking**:
   - New warehouse cost tracked from day 1 (Jan 16).
   - Compare to budget: €200k/month = €6,667/day.
   - Alert if daily cost >€7,500 (10% over).

2. **Variance Analysis**:
   - Weekly review: Actual vs. budget, actual vs. prior year (old warehouse same period).
   - Two-way comparison catches issues.

3. **Cost Trend Dashboard**:
   - Plot daily cost: Old warehouse (Jan 1-15) vs. new warehouse (Jan 16-31).
   - Visual discontinuity? Investigate (should be smooth if well-planned).

**Corrective Actions**:

1. **Cost Overrun**: If new warehouse 20% over budget by end of month:
   - Root cause: Overtime due to unfamiliarity with new layout.
   - Action: Accelerate training. Hire temporary supervisors.
   - Target: Return to budget by month 2.

2. **Cost Underrun**: If new warehouse 20% under budget:
   - Potential issue: Deferred maintenance (cutting corners).
   - Action: Inspect facility. Ensure quality not compromised for cost savings.

**9. Business Continuity and Cost**

**Risk**: Replacement fails (new warehouse has structural issue). Must revert to old warehouse.

**Cost Impact**:
- Old warehouse already archived (archivedAt set, line 43).
- Lease terminated.
- Reverting requires new lease (higher rate, short notice) or temporary 3PL (expensive).

**Mitigation**:
- **Delay archival**: Don't archive old warehouse immediately on replacement. Wait 30 days (validation period). Keep lease active as backup.
- **Phased cutover**: Operate both warehouses in parallel for 2 weeks. Gradual stock transfer. Only archive old warehouse when new warehouse proven stable.
- **Cost Reserve**: Budget 10% contingency for replacement projects. €100k setup cost → €110k approved budget (€10k reserve for unforeseen issues).

**Implementation**: Extend ReplaceWarehouseUseCase to support `archivalDelayDays` parameter. Archive old warehouse automatically after delay if no issues reported.

**10. Strategic Insights from Cost History**

**Use Case**: Company plans to replace 10 warehouses over next 3 years. How to prioritize?

**Analysis**:
```sql
-- Identify high-cost, low-efficiency warehouses
SELECT 
  w.business_unit_code,
  w.location,
  w.capacity,
  AVG(c.total_cost / w.stock) AS cost_per_unit,
  AVG(w.stock / w.capacity) AS utilization_rate
FROM db_warehouse w
JOIN warehouse_cost_snapshot c 
  ON w.business_unit_code = c.business_unit_code
WHERE w.archived_at IS NULL
  AND c.snapshot_date > NOW() - INTERVAL '12 months'
GROUP BY w.business_unit_code, w.location, w.capacity
ORDER BY cost_per_unit DESC, utilization_rate ASC;

-- Top results: Warehouses with high cost/unit AND low utilization
-- Priority 1: VETSBY-001 (€5,000/unit, 40% utilization) → Replace or close
-- Priority 2: HELMOND-001 (€3,500/unit, 55% utilization) → Replace with smaller, efficient facility
```

**Decision Rule**: Replace warehouses where `expected_cost_reduction × facility_lifetime > replacement_cost`.

**Conclusion**: 
Preserving cost history via businessUnitCode continuity is critical for:
1. Financial reporting (consistent P&L)
2. Budget planning (accurate baselines)
3. Performance benchmarking (old vs. new efficiency)
4. Audit compliance (traceable costs)
5. Strategic planning (data-driven replacement prioritization)

Current implementation (ReplaceWarehouseUseCase preserving businessUnitCode and createdAt) is architecturally sound. Extend with cost tracking schema (warehouse_cost_snapshot table) to fully leverage this design.

## Instructions for Candidates
Before starting the case study, read the [BRIEFING.md](BRIEFING.md) to quickly understand the domain, entities, business rules, and other relevant details.

**Analyze the Scenarios**: Carefully analyze each scenario and consider the tasks provided. To make informed decisions about the project's scope and ensure valuable outcomes, what key information would you seek to gather before defining the boundaries of the work? Your goal is to bridge technical aspects with business value, bringing a high level discussion; no need to deep dive.
