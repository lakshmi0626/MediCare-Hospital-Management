# MediCare System Architecture

## Monorepo Layout
- `frontend/`: React 19 + Vite + Tailwind CSS + Recharts + Axios SPA.
- `backend/`: Java 21 Spring Boot 3.5 REST API + Spring Security + Spring Data JPA + Flyway + OpenPDF + Springdoc OpenAPI.
- `database/`: Normalized PostgreSQL DDL migrations (`migrations/001_initial_schema.sql`) and seed scripts (`seed/001_seed_data.sql`).
- `docs/`: Architecture, database design, API docs, and Postman collection.

## Backend Layering
1. **Controller Layer (`com.medicare.controller`)**: Validates DTOs (`@Valid`), enforces `@PreAuthorize` role guards, binds `@AuthenticationPrincipal UserPrincipal`, delegates to services.
2. **Service Layer (`com.medicare.service`)**: Transactional business logic (`@Transactional`), double-booking pessimistic lock checks, FEFO stock deduction, billing calculations, PDF generation, and audit logging.
3. **Repository Layer (`com.medicare.repository`)**: Spring Data JPA repositories with JPQL queries and pessimistic write locks.
4. **Security Layer (`com.medicare.security`)**: Stateless `JwtAuthenticationFilter` + `JwtService` + `CustomUserDetailsService` + `SecurityConfig`.

## Concurrency & Integrity Highlights
- **Appointment Double-Booking Prevention**: Combines `@Lock(LockModeType.PESSIMISTIC_WRITE)` in `AppointmentRepository.findConflictingActiveAppointments` with a PostgreSQL partial unique index `uq_active_doctor_slot` on `(doctor_id, appointment_date, start_time) WHERE status NOT IN ('CANCELLED', 'NO_SHOW')`.
- **Pharmacy Stock Safety**: `PharmacyService.createSale` runs inside `@Transactional`, sorts valid non-expired batches by earliest expiry (FEFO), and rejects any request exceeding available non-expired stock.
