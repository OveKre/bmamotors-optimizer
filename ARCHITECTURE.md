# Architecture

## Summary

The project is a standalone Spring Boot service that models the BMA Motors workshop domain and exposes a scheduling optimizer over HTTP. The goal is to keep the algorithmic core independent from transport and persistence concerns so that the same optimizer can later be called from the Laravel `bmamotors` application, a CLI tool, or a batch import pipeline.

## Layers

### API layer

- `OptimizationController` accepts JSON requests and returns JSON responses.
- `ApiExceptionHandler` converts validation and semantic errors into HTTP 400 responses.

### Domain layer

- `OptimizationRequest` carries workshop capacity, working horizon, bookings, and tasks.
- `RepairBayResource`, `ExistingBooking`, and `ServiceTask` describe the input model.
- `ScheduledAssignment`, `RejectedTask`, `ConstraintViolationDetail`, `OptimizationMetrics`, and `OptimizationResult` describe the output model.

### Application / optimization layer

- `SchedulerOptimizationService` validates the request, seeds occupancy, generates candidates, orders tasks by heuristic priority, and runs backtracking search with forward checking.
- `BenchmarkScenarioFactory` and `OptimizerBenchmarkRunner` provide deterministic load scenarios for performance testing.

## Algorithm variants considered

### 1. Greedy first-fit

Advantages:

- easiest to implement
- predictable runtime

Disadvantages:

- often assigns flexible work too early into scarce resources
- can reject tasks even when a feasible global solution exists
- weak academic argument for “greater complexity”

### 2. CSP + heuristics

Advantages:

- matches the real problem shape: resources, time windows, conflicts, and capability constraints
- allows correctness reasoning around hard constraints
- provides a defensible balance between quality and implementation complexity

Disadvantages:

- worst-case runtime is exponential
- requires pruning and a node limit for operational safety

This is the chosen design.

### 3. Rule engine only

Advantages:

- good for deterministic policy checks
- easy to explain as a business-rule layer

Disadvantages:

- weak at global schedule quality
- tends to devolve into sequential local decisions
- better suited for pricing or discount logic than workshop bay scheduling

## Scheduling flow

1. Validate the request and normalize defaults.
2. Build the working-day horizon and remove blocked dates.
3. Create an occupancy calendar from active bays and working dates.
4. Seed existing bookings into the occupancy calendar.
5. Convert every task into a normalized `TaskContext` with rounded slot counts.
6. Generate all static candidate placements that satisfy bay compatibility and time windows.
7. Sort tasks using “most constrained first”, then priority, then duration.
8. Recursively search placements with forward checking.
9. Score candidate placements using:
   higher task priority,
   earlier scheduling,
   preferred date bonus,
   adjacency bonus,
   fragmentation penalty.
10. Return the best full schedule found before the node limit.

## Correctness argument

The optimizer enforces hard constraints before every reservation:

- `canReserve` ensures no overlap with already occupied slots.
- candidate generation only emits placements on active compatible bays.
- latest start and latest end checks prevent overflow past working hours.
- blocked dates are removed before search begins.
- capability sets are checked with containment, so a bay never receives a task it cannot perform.

Therefore every produced assignment is feasible with respect to the encoded constraints. Tasks that cannot be placed are returned as explicit rejections with a machine-readable reason.

## Complexity

Let:

- `T` = number of tasks
- `B` = number of active bays
- `D` = number of working dates
- `S` = number of start slots per day

### Candidate generation

For each task, the optimizer may inspect up to `B * D * S` placements.

- Time: `O(T * B * D * S)`
- Memory: `O(T * B * D * S)` in the worst case if all placements are feasible

### Constraint checking for one candidate

Each check scans the slots used by the task plus buffer.

- Time: `O(R)`
- `R` = reserved slots for that task

### Search

The recursive CSP search is exponential in the worst case because it explores alternative placements for multiple tasks.

- Worst-case time: `O(C^T)` where `C` is the average number of feasible candidates per task
- Worst-case memory: `O(T + B * D * S)` for recursion plus occupancy state

In practice the search is reduced by:

- candidate pre-filtering
- most-constrained-first ordering
- forward checking
- node-limit cut-off

## Edge cases

- no working dates after blocked-date filtering
- task duration longer than working day
- existing booking outside workday bounds
- duplicate bay IDs
- task with invalid date or time window
- no lift-capable bay for lift-required work
- task requiring capabilities no bay supports
- node limit reached before exploring the full search space
