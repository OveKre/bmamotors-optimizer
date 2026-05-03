# Technical Memo

## Problem and requirements

BMA Motors needs an optimization module for workshop scheduling. The input consists of repair bays, existing bookings, working-day limits, and incoming service requests. The optimizer must respect lift requirements, capability constraints, service durations, buffer times, and booking windows while maximizing successfully scheduled work.

This module is intentionally built as a Java Spring Boot service even though the source business domain already exists in the `bmamotors` application. The purpose of the separate implementation is to make the scheduling core explicit and analyzable as a standalone algorithmic component.

Measured goals:

- return only constraint-safe placements
- schedule as many tasks as possible before rejecting any
- keep runtime acceptable for admin use
- expose measurable metrics for schedule quality and search effort

## Design variants and decision

Three variants were considered:

1. Greedy first-fit
2. CSP with heuristics
3. Rule engine only

Greedy first-fit is easy but makes poor global decisions. A pure rule engine is useful for hard checks but weak for search. CSP with heuristics was selected because the problem is naturally constraint-based and requires better-than-local decision making.

## Existing-system compatibility

The module is designed to accept data that matches the original BMA Motors booking domain:

- repair bays with lift capability and active status
- service durations and lift requirements
- existing bookings with day and start time
- incoming tasks with date windows, priority, and capability constraints

The linkage back to the source system is documented separately in `EXISTING_SYSTEM_CONTEXT.md`, including commit references from the predecessor repository.

## Big-O and risks

Candidate generation is `O(T * B * D * S)`. Search is exponential in the worst case, approximately `O(C^T)` where `C` is the average feasible candidate count per task. Memory is dominated by the occupancy grid plus recursion depth.

Main risks:

- search-space explosion on large inputs
- overly aggressive heuristics harming solution quality
- mismatch between workshop domain data and API input assumptions

Mitigations:

- node-limit cut-off
- deterministic benchmark scenarios
- explicit rejected-task reporting

## Workload evidence

This project should be evidenced with:

- commit history
- CI runs
- benchmark outputs
- documentation updates
- `WORKLOG.md` entries that separate source-domain precursor work from the Java port itself
