# Validesk Backend - Complete Documentation

## Overview

**Technology Stack:** Java 17 | Spring Boot 4.1.0 | Maven | H2 Database | JWT Authentication

The backend provides a REST API for managing employee attendance, leave requests, work-from-home tracking, and validation workflows. It uses JWT-based stateless authentication with role-based access control.

---

## Architecture

### Directory Structure

```
backend/
├── src/main/java/com/validesk/attendance/
│   ├── AttendanceApplication.java          (Main entry point)
│   ├── config/
│   │   ├── AppProperties.java              (Configuration properties)
│   │   └── SecurityConfig.java             (Spring Security + JWT setup)
│   ├── controller/                         (REST endpoints - 10 controllers)
│   │   ├── AuthController.java
│   │   ├── WorkEntryController.java
│   │   ├── LeaveRequestController.java
│   │   ├── WFHRequestController.java
│   │   ├── UserController.java
│   │   ├── PeriodController.java
│   │   ├── ValidationRunController.java
│   │   ├── MismatchController.java
│   │   ├── ExportController.java
│   │   └── NotificationController.java
│   ├── service/                            (Business logic - 13+ services)
│   │   ├── AuthService.java
│   │   ├── JwtService.java
│   │   ├── JwtAuthenticationFilter.java
│   │   ├── WorkEntryService.java
│   │   ├── LeaveRequestService.java
│   │   ├── WFHRequestService.java
│   │   ├── CurrentUserService.java
│   │   ├── AppUserDetailsService.java
│   │   ├── AttendancePolicyService.java
│   │   ├── ExcelParserService.java
│   │   ├── ValidationService.java
│   │   ├── ExportService.java
│   │   ├── NotificationService.java
│   │   └── AuditService.java
│   ├── model/                              (Domain entities)
│   │   ├── AppUser.java
│   │   ├── WorkEntry.java
│   │   ├── LeaveRequest.java
│   │   ├── WFHRequest.java
│   │   ├── AttendancePeriod.java
│   │   ├── ValidationRun.java
│   │   ├── Mismatch.java
│   │   ├── ExcelUpload.java
│   │   ├── ConfirmedHoliday.java
│   │   ├── Notification.java
│   │   ├── AuditLog.java
│   │   └── Enums (Role, WorkType, EntryStatus, etc.)
│   ├── repository/                         (JPA repositories - 11 repos)
│   │   ├── UserRepository.java
│   │   ├── WorkEntryRepository.java
│   │   ├── LeaveRequestRepository.java
│   │   └── [Others...]
│   └── dto/                                (Data transfer objects)
│       ├── AuthDtos.java
│       ├── RequestDtos.java
│       ├── WorkEntryDto.java
│       └── [Others...]
├── src/main/resources/
│   └── application.yml                     (Configuration)
├── pom.xml                                 (Maven dependencies)
└── target/
    └── app.jar                             (Compiled JAR)
```

---

## Prerequisites

- **Java 17+** (Check: `java -version`)
- **Maven 3.8+** (Check: `mvn -version`)
- **Git** (for cloning)

---

## Setup & Installation

### Step 1: Prerequisites Check
```bash
java -version      # Should be 17+
mvn -version       # Should be 3.8+
```

### Step 2: Navigate to Backend Directory
```bash
cd backend
```

### Step 3: Set Environment Variables
```bash
export VALIDESK_JWT_SECRET="your-secret-key-minimum-32-characters-long"
export VALIDESK_MANAGER_SIGNUP_CODE="MANAGER-SETUP"
export VALIDESK_UPLOAD_DIR="uploads"
export DATABASE_URL="jdbc:h2:file:./data/validesk;MODE=PostgreSQL;DATABASE_TO_UPPER=false"
export DATABASE_USERNAME="sa"
export DATABASE_PASSWORD=""
export PORT="8080"
```

**Or** create a `.env` file in the backend directory and load it.

### Step 4: Build the Project
```bash
mvn clean package
```

This compiles the code, runs tests, and creates `target/app.jar`.

### Step 5: Run the Application
```bash
java -jar target/app.jar
```

Or with custom port:
```bash
PORT=9090 java -jar target/app.jar
```

**Expected Output:**
```
Started AttendanceApplication in X.XXX seconds
```

Backend runs on `http://localhost:8080` by default.

---

## Configuration (application.yml)

```yaml
server:
  port: ${PORT:8080}

spring:
  datasource:
    url: ${DATABASE_URL:jdbc:h2:file:./data/validesk;MODE=PostgreSQL}
    username: ${DATABASE_USERNAME:sa}
    password: ${DATABASE_PASSWORD:}
  jpa:
    hibernate:
      ddl-auto: update              # Auto-create/update schema
    open-in-view: false
  servlet:
    multipart:
      max-file-size: 25MB
      max-request-size: 100MB

validesk:
  jwt-secret: ${VALIDESK_JWT_SECRET:...}
  manager-signup-code: ${VALIDESK_MANAGER_SIGNUP_CODE:...}
  upload-dir: ${VALIDESK_UPLOAD_DIR:uploads}
```

---

## Database

### Type
H2 (file-based, embedded)

### Location
`./data/validesk.h2.db` (automatically created)

### Access
H2 Console: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:file:./data/validesk`
- User: `sa`
- Password: (leave blank)

### Schema
Auto-created from entity models. Tables:
- `app_user` - Employees and managers
- `work_entry` - Daily attendance records
- `leave_request` - Leave applications
- `wfh_request` - Work from home requests
- `attendance_period` - Billing periods
- `validation_run` - Excel validation sessions
- `mismatch` - Discrepancy records
- `notification` - User notifications
- `audit_log` - Change history

### Reset Database
```bash
rm -rf ./data/          # Deletes H2 file
# Restart application - schema auto-creates
```

---

## Authentication & Security

### JWT Flow

1. **User Registration/Login** → POST `/auth/register` or `/auth/login`
2. **Backend** → Validates credentials, generates JWT token (12-hour expiry)
3. **Client** → Stores token in localStorage
4. **Subsequent Requests** → Include `Authorization: Bearer <token>` header
5. **JwtAuthenticationFilter** → Parses token, extracts user info, sets SecurityContext
6. **@PreAuthorize** → Validates role-based access

### Token Structure
```
Header: {alg: "HS256"}
Payload: {sub: "email", uid: number, role: "ROLE_NAME", iat: timestamp, exp: timestamp}
Signature: HMAC-SHA256
```

### Security Configuration
- **CSRF:** Disabled (appropriate for stateless JWT)
- **Session:** STATELESS
- **CORS:** All origins allowed, all methods enabled
- **Password Encoding:** BCrypt
- **Public Endpoints:**
  - `POST /auth/login`
  - `POST /auth/register`
  - `GET /auth/setup`
  - `GET /users/managers`
  - `OPTIONS /**` (CORS preflight)

### Protected Endpoints
All other endpoints require:
- Valid JWT token in `Authorization: Bearer <token>` header
- Optional: Role-based checks (`@PreAuthorize("hasRole('EMPLOYEE')")`)

---

## API Endpoints Reference

### Authentication

| Method | Endpoint | Auth | Role | Description |
|--------|----------|------|------|-------------|
| POST | `/auth/register` | No | Any | Register new user (manager/employee) |
| POST | `/auth/login` | No | Any | Login and get JWT token |
| GET | `/auth/setup` | No | - | Check if managers exist, setup required |

**Register Request:**
```json
{
  "name": "John Doe",
  "email": "john@test.com",
  "password": "secure-password",
  "role": "EMPLOYEE",           // or "MANAGER"
  "managerId": 2,               // Required for EMPLOYEE
  "employeeCode": "EMP001",     // Optional
  "managerSignupCode": "MANAGER-SETUP"  // Required for 2nd+ MANAGER
}
```

**Login Request:**
```json
{
  "email": "john@test.com",
  "password": "secure-password"
}
```

**Response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "user": {
    "id": 2,
    "name": "John Doe",
    "email": "john@test.com",
    "role": "EMPLOYEE",
    "managerId": 1,
    "employeeCode": "EMP001"
  }
}
```

---

### Users

| Method | Endpoint | Auth | Role | Description |
|--------|----------|------|------|-------------|
| GET | `/users/managers` | No | - | List all managers (for employee setup) |
| GET | `/users/team` | Yes | MANAGER | Get manager's team members |
| GET | `/users/{id}` | Yes | - | Get user details |

---

### Work Entries

| Method | Endpoint | Auth | Role | Description |
|--------|----------|------|------|-------------|
| GET | `/work-entries` | Yes | - | List entries (date range required) |
| PATCH | `/work-entries/{id}` | Yes | - | Update entry type/location |

**Query Parameters:**
```
start=YYYY-MM-DD    (Required)
end=YYYY-MM-DD      (Required)
employeeId=N        (Optional, for managers viewing team)
```

---

### Leave Requests

| Method | Endpoint | Auth | Role | Description |
|--------|----------|------|------|-------------|
| GET | `/leave-requests` | Yes | - | List requests (own if EMPLOYEE, all if MANAGER) |
| POST | `/leave-requests` | Yes | EMPLOYEE | Create new request |
| POST | `/leave-requests/{id}/approve` | Yes | MANAGER | Approve request |
| POST | `/leave-requests/{id}/reject` | Yes | MANAGER | Reject request |

**Create Request:**
```json
{
  "startDate": "2026-05-26",
  "endDate": "2026-05-28",
  "leaveType": "CASUAL",     // CASUAL, SICK, EMERGENCY, LT, CO, CH, OTHER
  "comment": "Personal time"
}
```

---

### WFH Requests

| Method | Endpoint | Auth | Role | Description |
|--------|----------|------|------|-------------|
| GET | `/wfh-requests` | Yes | - | List WFH requests |
| POST | `/wfh-requests` | Yes | EMPLOYEE | Create WFH request |
| POST | `/wfh-requests/{id}/approve` | Yes | MANAGER | Approve request |
| POST | `/wfh-requests/{id}/reject` | Yes | MANAGER | Reject request |

**Create Request:**
```json
{
  "startDate": "2026-05-26",
  "endDate": "2026-05-26",
  "reason": "Doctor appointment"
}
```

---

### Validation & Excel

| Method | Endpoint | Auth | Role | Description |
|--------|----------|------|------|-------------|
| POST | `/validation-runs/upload` | Yes | MANAGER | Upload Excel file |
| POST | `/validation-runs/{id}/confirm-holidays` | Yes | MANAGER | Confirm holidays |
| GET | `/validation-runs` | Yes | MANAGER | List validation runs |
| GET | `/mismatches` | Yes | MANAGER | List mismatches found |
| DELETE | `/mismatches/{id}` | Yes | MANAGER | Resolve mismatch |

---

### Periods & Export

| Method | Endpoint | Auth | Role | Description |
|--------|----------|------|------|-------------|
| GET | `/periods` | Yes | - | List periods |
| POST | `/periods/finalize` | Yes | MANAGER | Lock period |
| GET | `/exports/validation-runs/{id}.{format}` | Yes | MANAGER | Export (csv/xlsx) |

---

## Key Features & Services

### Attendance Policy Service
Automatically generates default attendance entries:
- **Weekdays (Mon-Fri):** 8 hours WORK, location alternates (OFFICE/WFH)
- **Weekends (Sat-Sun):** LEAVE (WH code), 0 hours
- Triggered on user login or period creation

### Leave Management
- Multiple leave types: CASUAL, SICK, EMERGENCY, LT, CO, CH, OTHER
- Manager approval workflow: PENDING → APPROVED/REJECTED
- Employees can submit date ranges
- Conflicts prevent overlapping requests

### Excel Validation
- Upload employee timesheet Excel files
- Parse and compare against policy
- Detect mismatches (extra hours, missing days, etc.)
- Holiday confirmation workflow
- Generate CSV/XLSX exports

### Audit Logging
- Tracks all changes to entries, requests, decisions
- Timestamp and user information captured
- Useful for compliance and debugging

---

## Development & Debugging

### Build
```bash
mvn clean compile              # Compile only
mvn clean package             # Build JAR
mvn clean package -DskipTests  # Skip tests
```

### Run Tests
```bash
mvn test                       # Run all tests
mvn test -Dtest=ClassName     # Run specific test
```

### IDE Setup (IntelliJ)
1. Open project
2. Configure JDK 17: Project Settings → SDK
3. Enable annotation processing: Build, Execution, Deployment → Compiler → Annotation Processors
4. Run → Edit Configurations → Add "Application"
   - Main class: `com.validesk.attendance.AttendanceApplication`
   - VM options: `-Dspring.profiles.active=dev`

### Logs
```bash
java -jar target/app.jar 2>&1 | tee app.log

# Debug logging
DEBUG=true java -jar target/app.jar
```

---

## Common Issues & Fixes

| Issue | Cause | Fix |
|-------|-------|-----|
| `JWT_SECRET not configured` | Missing env var | Set `VALIDESK_JWT_SECRET` |
| `Port 8080 already in use` | Another app using port | Use `PORT=9090 java -jar ...` |
| `H2 database locked` | Multiple instances running | Kill existing process, delete `./data/` |
| `403 Forbidden on protected endpoints` | Missing/invalid token | Include valid JWT in Authorization header |
| `Cannot find main class` | JAR not built | Run `mvn clean package` first |

---

## Enhancements & Future Work

### High Priority
1. **Add request validation** - Input sanitization, constraint validation
2. **Implement rate limiting** - Prevent brute force attacks
3. **Add refresh tokens** - Rotate JWT tokens securely
4. **Implement soft deletes** - Archive instead of hard delete
5. **Add comprehensive error handling** - Structured error responses

### Medium Priority
1. **Database migrations** - Flyway or Liquibase for schema versioning
2. **Caching layer** - Redis for frequent queries (managers list, periods)
3. **API versioning** - /v1/, /v2/ for backward compatibility
4. **Request signing** - Digital signatures for sensitive operations
5. **Batch operations** - Bulk approve/reject requests

### Low Priority
1. **Microservices** - Split into validation, export, notification services
2. **Message queue** - Async processing with RabbitMQ/Kafka
3. **Advanced analytics** - Dashboard queries, reporting
4. **Third-party integrations** - Slack, email notifications
5. **Mobile app support** - OAuth2 for native apps

### Technical Debt
1. **Move to Spring Data REST** - Auto-generate endpoints
2. **Implement Query DSL** - Type-safe queries
3. **Add Swagger/OpenAPI** - Auto-generated API docs
4. **Unit test coverage** - Aim for 80%+ coverage
5. **Contract testing** - Pact for API contracts

---

## Deployment

### Docker
Create `Dockerfile`:
```dockerfile
FROM openjdk:17-slim
COPY target/app.jar /app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
```

Build and run:
```bash
docker build -t validesk-backend .
docker run -p 8080:8080 -e VALIDESK_JWT_SECRET=... validesk-backend
```

### Production Checklist
- [ ] Set strong JWT secret (32+ random characters)
- [ ] Configure production database (PostgreSQL/MySQL)
- [ ] Set secure manager signup code
- [ ] Enable HTTPS/TLS
- [ ] Configure CORS for production domain
- [ ] Set up log aggregation
- [ ] Configure backups
- [ ] Monitor application health
- [ ] Set up alerts for errors

---

## Performance Tips

1. **Database Indexing:** Add indexes on frequently queried columns (email, dates)
2. **Connection Pooling:** HikariCP configured by default
3. **Query Optimization:** Lazy load relationships, use projections
4. **Caching:** Cache manager list, periods (change rarely)
5. **Pagination:** Implement for large datasets (leave history, work entries)

---

## Support & Resources

- **Spring Boot Docs:** https://spring.io/projects/spring-boot
- **Spring Security:** https://spring.io/projects/spring-security
- **JJWT Library:** https://github.com/jwtk/jjwt
- **H2 Database:** https://www.h2database.com
