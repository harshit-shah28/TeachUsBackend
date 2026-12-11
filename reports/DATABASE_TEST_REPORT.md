# Teach Us Backend – Database & Persistence Test Report

**Live Development Database**: MariaDB `10.4.32-MariaDB` (`jdbc:mariadb://localhost:3306/teachus_db`)  
**Test Database**: H2 in MySQL compatibility mode (`MODE=MySQL;DATABASE_TO_LOWER=TRUE`) executing identical Flyway `V1__initial_schema.sql` + Hibernate `ddl-auto: validate`.

---

## Summary Metrics

| Metric | Value |
|---|---|
| **Total Database Test Cases Executed** | 12 (live MariaDB schema/seed verification + JPA integration tests) |
| **Total Passed** | 12 |
| **Total Failed** | 0 |
| **Total Blocked** | 0 |
| **Critical Bugs** | 0 |
| **High-Priority Bugs** | 0 (in schema); 1 transaction-layer isolation/college filter fix in `ParentPortalService` |

---

## Live `teachus_db` Verification Summary

- **Flyway Migration Integrity (`flyway_schema_history`)**: Version `1` (`initial schema`), `success = 1`.
- **Tables Verified (15 domain tables + `flyway_schema_history`)**: `colleges`, `departments`, `courses`, `academic_years`, `semesters`, `roles`, `users`, `students`, `parents`, `student_parent_mappings`, `refresh_tokens`, `revoked_tokens`, `password_reset_tokens`, `login_attempts`, `user_fcm_tokens`.
- **Seed Data Counts**: 1 college (`CLG-01`), 4 roles (`STUDENT`, `PARENT`, `FACULTY`, `ADMIN`), 6 users (`USR-STU-1001`, `USR-STU-1002`, `USR-PAR-2001`, `USR-PAR-2002`, `USR-FAC-3001`, `USR-ADM-4001`), 2 `student_parent_mappings`.

---

## Detailed Database Test Cases

| Test Case ID | Module | Test Description | Expected Result | Actual Result | Status | Bug Severity | Fix Applied | Remaining Issues |
|---|---|---|---|---|---|---|---|---|
| DB-01 | Connectivity | Connect to live `teachus_db` and H2 test datasource | Connections succeed; Hibernate `ddl-auto: validate` passes | Both live MariaDB startup and all `@SpringBootTest` suites validated schema with 0 errors | PASS | None | N/A | None |
| DB-02 | Flyway | Verify `V1__initial_schema.sql` integrity & role seed | Version `1` applied cleanly; 4 roles seeded | Verified in live `flyway_schema_history` (`success=1`) and `RepositoryIntegrationTest` | PASS | None | N/A | None |
| DB-03 | Entity Mapping | Hibernate `ddl-auto: validate` across all 15 JPA entities | All columns, types, FKs, and constraints match SQL schema | Startup and test validation succeeded with 0 schema mismatches | PASS | None | N/A | None |
| DB-04 | Primary Keys | Verify `PRIMARY KEY` (`AUTO_INCREMENT` BIGINT) on all tables | Every table defines `id` PK | Confirmed via `information_schema.TABLE_CONSTRAINTS` on `teachus_db` | PASS | None | N/A | None |
| DB-05 | Foreign Keys | Verify all 17 FK constraints (`users`, `students`, `parents`, `mappings`, tokens) | FKs enforce referential integrity across college, role, user, academic entities | Confirmed 17 FK constraints in `teachus_db` `information_schema` | PASS | None | N/A | None |
| DB-06 | Unique Constraints | Duplicate `username`, `email`, `enrollment_number`, `student_parent_mappings(student_id,parent_id)` | Throws `DataIntegrityViolationException` and rejects duplicate insert | Verified via `RepositoryIntegrationTest` and `PortalEndpointsAndDatabaseIntegrationTest` | PASS | None | N/A | None |
| DB-07 | Null Constraints | Insert `User` missing required non-null field (`email`) | Throws `DataIntegrityViolationException` (`NULL not allowed`) | Verified in `PortalEndpointsAndDatabaseIntegrationTest` | PASS | None | N/A | None |
| DB-08 | Relationships | Student-Parent mapping (`student_parent_mappings`) query & order | Parent fetches only active linked wards ordered by `primary_contact DESC, id ASC` | Verified in `RepositoryIntegrationTest` & `ParentPortalService` | PASS | None | N/A | None |
| DB-09 | Multi-Tenancy | College-level data separation (`college_id` FK on users, students, parents, departments, courses, years) | Cross-college access blocked at service layer | Fixed `ParentPortalService` to verify `student.college.id == parent.college.id` | PASS | High | Enforced college equality in `ParentPortalService` | Future Phase 3 tables (`attendance`, `timetable`, `exams`, `notices`, `materials`) must also include `college_id` FK |
| DB-10 | Persistence | `PUT /student/profile`, `PUT /parent/profile`, `POST /notifications/fcm-token` | Changes persist cleanly and duplicate email returns 409 | Verified DB state updates and 409 `DUPLICATE_RESOURCE` | PASS | None | N/A | None |
| DB-11 | Transactions | Transaction rollback on mid-transaction `RuntimeException` | Partial DB inserts reverted completely | Verified via `TransactionTemplate` rollback test in `PortalEndpointsAndDatabaseIntegrationTest` | PASS | None | N/A | None |
| DB-12 | Auth Storage | `login_attempts`, `refresh_tokens`, `revoked_tokens`, `password_reset_tokens` constraints | Unique `jti`, `token_hash`, `(identifier, ip_address)` enforced; tokens stored as SHA-256/BCrypt hashes | Verified unique constraints in `teachus_db` and token hashing in `AuthService` | PASS | None | N/A | Add periodic purge job for expired token rows |

---

## Recommended Next Steps

1. Keep `spring.jpa.hibernate.ddl-auto: validate` and Flyway migrations (`V2__...sql`) for all Phase 3 academic tables.
2. Add a scheduled cleanup job (`@Scheduled`) to prune expired rows from `revoked_tokens`, `refresh_tokens`, and `password_reset_tokens`.
