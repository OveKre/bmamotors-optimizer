# Worklog

This log separates:

- precursor domain work done in the original `bmamotors` system
- direct implementation work for this Java Spring Boot optimizer

Important note:
The first block is a reconstructed evidence log based on `bmamotors` commit history and issue clusters. It should be reviewed by the author before final submission, but it is intentionally marked as precursor domain work rather than direct Java implementation work.

## Total

- Precursor domain and workflow work reused from `bmamotors`: `55.5 h`
- Direct Java optimizer implementation and submission artifacts: `33.0 h`
- Combined evidence total: `88.5 h`

## Evidence Table

| Date / Period | Hours | Work item | Type | Evidence |
| --- | ---: | --- | --- | --- |
| 2026-01-22 | 5.5 | Booking timezone, holiday blocking, and first workshop scheduling constraints in the source domain | Precursor | `48742f3` |
| 2026-02-16 | 4.5 | Bay-based scheduling model and repair-bay compatibility logic | Precursor | `c72e54a`, `7b0606a` |
| 2026-02-18 | 6.0 | Duration override workflow, resize persistence, and timeline-safe duration handling | Precursor | `5ee975b`, `79d0e3b` |
| 2026-02-18 to 2026-02-19 | 7.0 | Multi-day booking handling, on-hold flow, and schedule extension logic | Precursor | `497efd7`, `529a843` |
| 2026-02-25 | 7.0 | Multi-service booking support with combined duration behavior | Precursor | `2570ed7`, `tests/Feature/MultiServiceBookingTest.php` |
| 2026-02-16 to 2026-03-24 | 6.5 | Workstation drag/drop management and operator-facing schedule manipulation | Precursor | `449d6fa`, `3c47219`, `tests/Feature/WorkstationMoveBookingTest.php` |
| 2026-04-01 to 2026-04-02 | 7.0 | Workstations board redesign, jobs separation, and work-order schedule defaults | Precursor | `34800e8`, `85ebeb4`, `538bf70` |
| 2026-04-09 to 2026-04-13 | 7.5 | Availability UX, next-available logic, workstation schedule fixes, and admin booking flow hardening | Precursor | `b3bee43`, `dfbf53c`, `db2efe9`, `2f8abf6` |
| 2026-04-29 | 4.5 | Booking time column hardening and temporal consistency fixes | Precursor | `5ea447d`, `1b74019` |
| 2026-05-03 | 8.0 | Spring Boot project setup, API contract, domain records, validation, Checkstyle, Spotless, JaCoCo, and CI workflow | Java implementation | `7f6b4c0`, `https://github.com/OveKre/bmamotors-optimizer` |
| 2026-05-03 | 10.0 | CSP/backtracking optimizer, candidate generation, forward checking, scoring, and scarce-lift preservation heuristic | Java implementation | `7f6b4c0`, `https://github.com/OveKre/bmamotors-optimizer` |
| 2026-05-03 | 7.0 | Unit tests, controller tests, benchmark smoke tests, runtime verification, and coverage enforcement | Java implementation | `mvn verify`, `target/site/jacoco`, `https://github.com/OveKre/bmamotors-optimizer/actions/runs/25278568862` |
| 2026-05-03 | 4.0 | README, architecture, test plan, performance report, technical memo, source-system linkage, and UI landing page | Java implementation | `7f6b4c0`, `https://github.com/OveKre/bmamotors-optimizer` |
| 2026-05-03 | 4.0 | GitHub publishing prep, repository setup, and submission packaging materials | Java implementation | `7f6b4c0`, `https://github.com/OveKre/bmamotors-optimizer` |

## Submission note

Current Java repository evidence:

- repository: `https://github.com/OveKre/bmamotors-optimizer`
- initial implementation commit: `7f6b4c096d5fe343eaf2a1a8a809fc72196f8b9f`
- CI run: `https://github.com/OveKre/bmamotors-optimizer/actions/runs/25278568862`

Before final submission, the author should still review the reconstructed precursor-hour estimates and adjust them if a more accurate personal time log exists.
