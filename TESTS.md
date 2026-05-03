# Tests

## Test strategy

The project uses three test layers:

- unit tests for the optimizer logic
- controller tests for HTTP contract and validation behavior
- benchmark smoke tests to ensure larger scenarios still complete successfully

## Covered scenarios

### `SchedulerOptimizationServiceTest`

- schedules a simple task into a compatible free bay
- rejects lift-only work when only non-lift capacity exists
- avoids overlap with existing bookings
- backtracks to reach a globally better solution
- respects date windows and capability requirements
- produces optimization metrics for mixed scheduled/rejected workloads

### `OptimizationControllerTest`

- returns a valid optimization result for a well-formed request
- returns HTTP 400 for invalid payloads

### `SchedulerBenchmarkSmokeTest`

- runs deterministic small, medium, and large scenarios
- verifies that the optimizer terminates and reports metrics

## Coverage goal

JaCoCo is configured to enforce at least 70% line coverage in the `com.bmamotors.optimizer.service` package during `mvn verify`.

## Recommended commands

```bash
mvn test
mvn verify
```

## Critical branches to watch

- overlap prevention in the occupancy calendar
- latest-start and latest-end window calculations
- rejection branch when no feasible placement remains
- node-limit handling
- backtracking branch ordering
