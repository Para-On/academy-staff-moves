# Staff Moves | Training contract

The full target behavior is described below. See [daily work](LABS.md) for what to implement. The starting branch intentionally leaves learner tasks open.


HR must move an employee without overwriting past reporting lines. The employee requests a different team and HR decides. A team history must reconstruct membership on any past day.

## Roles and reset values

Employee 11 or 12 can view their own profile and history, browse teams and request their own transfer. HR reviewer 21 reads records and decides only. Administrator 31 maintains employees and teams. Auditor 41 reads records and history only. All four roles are company-scoped.

Employee 11 Lea Tan (E011, lea@example.test) and 12 Nico Uy (E012, nico@example.test) both belong to Ops 101 since 1 January 2026. Finance 102 accepts moves. Legal 103 is closed to moves. In Bamboo, Lea belongs to Finance and only Bamboo has team 199. Cedar has lookup teams but no employees or transfers. Use the controlled business date 15 June 2026. All unqualified examples start in Acacia. Reset before each independent scenario. Use three isolated MySQL schemas. Credentials, routing, audit writer, lookups and authenticated sessions are supplied in the starter.

## Data dictionary

Use BIGINT id primary keys, indexed same-company foreign keys with restricted deletion, bounded text, UTC timestamps and explicit database constraints. Decisions, ownership and terminal timestamps are nullable until the action occurs. Each write and corresponding event commit together. Use the common contract for list envelopes, paging, field errors and action responses.

- **teams** • code unique, name, accepting BOOLEAN. The initial team lookup is supplied and extended on day 8.
- **employees** • code and normalized email separately unique, full_name, active. A new employee requires an initial team. Store team membership in assignments, never a writable current-team field.
- **assignments** • employee_id, team_id, starts_on DATE, ends_on DATE nullable and optional transfer_id unique. One open assignment per active employee. Store exclusive end dates. Use a unique nullable active marker and guard concurrent changes.
- **transfers** • employee_id, source_team_id, target_team_id, status, reason, submitted_at, decided_at, decided_by, rejection_reason. One PENDING transfer per employee.

## Functional rules and endpoint contract

Use the common /api prefix. GET /employees and GET /employees/{id} serve the directory. POST, PUT and DELETE follow the common directory contract. GET and POST /teams and PUT /teams/{id} manage the related list. GET /transfers/{id} applies the same scope as the workflow list. Return persisted records with generated IDs and domain field names in camelCase.

**SM-01** • Admin creates a profile with code, fullName, email and teamId. Enforce normalized email uniqueness and valid format. PUT changes only fullName and email. Filter by teamId against open assignments. Refuse deactivation during a pending move. Otherwise close the assignment on the business date and retain all history. Disallow same-day closure of a newly opened assignment.

**SM-02** • Admin creates a team with code, name and accepting. Edit name or accepting, never code. Non-accepting teams stay visible and cannot receive a transfer. Closing intake does not move existing members.

**SM-03** • POST /transfers takes targetTeamId and reason. Derive source from the open assignment. Reject inactive actors, missing team, closed intake, same-team moves and a second pending request. Pending leaves current membership unchanged.

**SM-04** • POST /transfers/{id}/approve locks the employee and rechecks pending status, source, target intake and open start date. Only one move per business date. Close the old row at today and open the target today. Store APPROVED and one event. Any failed check yields 409 and rolls back. A target team that is not accepting returns 409 INTAKE_CLOSED.

**SM-05** • POST /transfers/{id}/reject requires reason, records REJECTED and no assignment change. A fresh request is allowed. GET /employees/{id}/assignments (supplied) returns newest first. GET /transfers filters by status. Terminal actions cannot repeat.

**SM-06** • Directory shows code, name, email and current team. Team list shows intake and active count. The employee screen shows source, target, reason and a dated membership timeline. The reviewer sees the current source again before confirming. Preserve keyboard access, validation feedback, retry and state refresh from the common interface.

**SM-07** • Apply session, permission, audit and isolation rules to every write and read. Test direct API denials. The common release checks apply unchanged.

## Case register

Cases 01–04 cover rule 01, 05–06 cover rule 02, 07–08 cover rule 03, 09–11 cover rules 04–05, and 12–16 cover the interface and cross-cutting rules. Reference cases as SM-AC01 etc. Assert both response and persisted effect. Unless specified, malformed values return 400, domain conflicts 409, role failures 403 and private or missing rows 404.

- **SM-AC01** • Create E013, Mia Yu in Ops and change her name. She has exactly one open assignment after reload.
- **SM-AC02** • Reuse LEA@example.test with spaces for 409. Unknown team on create gives 400. No orphan assignment.
- **SM-AC03** • Start a pending move. Deactivation gives 409. Without the move deactivate Lea and verify her old team history remains.
- **SM-AC04** • Filter Ops by “nic” for Nico only. Finance initially has no people. Test two pages of size one.
- **SM-AC05** • Create team PAY with intake off. It is visible but unavailable as a target. Duplicate pay gives 409.
- **SM-AC06** • Turn Finance intake off. Ops membership remains unchanged. Direct employee edits cannot move teams.
- **SM-AC07** • Lea requests Finance with a valid reason. Current team stays Ops. Same team or Legal gives 409.
- **SM-AC08** • A second pending move for Lea conflicts. Nico can still submit. Two simultaneous Lea submissions produce one pending row.
- **SM-AC09** • Approve Lea on June 15. June 14 reads Ops and June 15 Finance. One row is open. Repeat returns 409.
- **SM-AC10** • Reject blank reason with 400. Valid rejection leaves Ops unchanged and permits resubmission.
- **SM-AC11** • Close Finance after submission then approve for 409. Race two approvals on an open target. Only one new assignment. Roll back both history writes on injected failure.
- **SM-AC12** • Check no session, wrong role, allowed role and read-only auditor. Denials never change state or history.
- **SM-AC13** • Read ID 199 from Acacia for 404. Repeat a same-ID write and verify Bamboo unchanged. Cedar directory count is zero. Reject forged identity. Verify another employee cannot read a private record by ID or count.
- **SM-AC14** • Filter the workflow by state. Expect only visible matching rows and total. Verify newest activity first with descending ID tie-break. One event per committed change, none for rollback.
- **SM-AC15** • Create by keyboard, double-click under delay, wait for one save and reload. Retain invalid data, focus the error and provide retry for a failed list. Check 390 and 1280 pixels.
- **SM-AC16** • Smoke the previous and new sandbox image. Verify health, sign-in, a scoped read and a persisted action. Recover to a compatible image and verify data again.

## Scope and revision

Implement just the base flow. No notifications, integrations, external accounts, dashboards or bulk exports. Treat any capstone as a separate assigned extension. If a ticket asks for a new behavior, record the question and have the mentor issue a revision first. Record a failed case, implementation and passing verification for a defect.
