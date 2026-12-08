# Portfolio Backend — Architecture

## Tech Stack

| Layer | Technology | Version |
|-------|-----------|---------|
| Language | Java | 21 |
| Framework | Spring Boot | 3.4.0 |
| Build Tool | Maven | 3.9.15 |
| Database | MongoDB | (Atlas / local) |
| Validation | Jakarta Bean Validation | via spring-boot-starter-validation |
| Testing | JUnit 5, Mockito, MockMvc, AssertJ | via spring-boot-starter-test |
| Packaging | executable JAR | spring-boot-maven-plugin |

## Project Structure

```
backend/
├── pom.xml
├── Dockerfile
├── application.properties
├── .env.example
├── .gitignore
└── src/
    ├── main/
    │   └── java/com/portfolio/backend/
    │       ├── PortfolioBackendApplication.java   # Spring Boot entry point
    │       ├── config/                            # Configuration beans
    │       │   ├── CorsConfig.java                # CORS mapping
    │       │   └── RateLimiterConfig.java         # Rate limit properties (maxRequests, windowSeconds)
    │       ├── controller/                        # REST layer
    │       │   └── ContactSubmissionController.java  # POST /api/contact
    │       ├── service/                           # Business logic
    │       │   ├── ContactSubmissionService.java  # Save submission to Mongo
    │       │   └── RateLimiterService.java        # Per-IP in-memory rate limiting
    │       ├── repository/                        # Data access
    │       │   └── ContactSubmissionRepository.java  # MongoRepository
    │       ├── model/                             # Domain entity
    │       │   └── ContactSubmission.java         # @Document contact_submissions
    │       ├── dto/                               # Request/Response objects
    │       │   ├── ContactSubmissionRequest.java  # Validated input
    │       │   └── ContactSubmissionResponse.java # Output DTO
    │       ├── exception/                         # Global error handling
    │       │   └── GlobalExceptionHandler.java    # @RestControllerAdvice
    │       └── filter/                            # Servlet filters
    │           └── RateLimitingFilter.java        # Rate limit on POST /api/contact
    └── test/
        └── java/com/portfolio/backend/
            ├── service/
            │   ├── RateLimiterServiceTest.java
            │   └── ContactSubmissionServiceTest.java
            ├── controller/
            │   └── ContactSubmissionControllerTest.java
            └── exception/
                └── GlobalExceptionHandlerTest.java
```

## Request Flow (Contact Submission)

```
Client (Frontend)
     │ POST /api/contact  {name, email, subject, message}
     ▼
┌─────────────────────────────────────┐
│  RateLimitingFilter (OncePerRequest)│  ← Only on POST /api/contact
│  - resolve client IP                │      Checks per-IP request count
│  - RateLimiterService.checkRateLimit│      429 Too Many Requests if exceeded
└─────────────────────────────────────┘
     │ allowed
     ▼
┌─────────────────────────────────────┐
│  ContactSubmissionController        │  ← @RestController, @RequestMapping("/api/contact")
│  - @Valid @RequestBody              │      Validates request fields (NotBlank, @Email, @Size)
│  - calls service.submit()           │      Returns 201 Created on success
└─────────────────────────────────────┘
     │ validation error → GlobalExceptionHandler (400)
     ▼
┌─────────────────────────────────────┐
│  ContactSubmissionService           │  ← @Service, business logic
│  - maps Request → ContactSubmission │      sets createdAt = Instant.now()
│  - repository.save(entity)          │
└─────────────────────────────────────┘
     ▼
┌─────────────────────────────────────┐
│  ContactSubmissionRepository        │  ← MongoRepository<ContactSubmission, String>
│  - saves to MongoDB collection      │      collection: contact_submissions
└─────────────────────────────────────┘
     ▼
Response: ContactSubmissionResponse {id, name, email, subject, message, createdAt}
```

## Configuration (`application.properties`)

- `server.port=${PORT:8080}` — port from env, default 8080
- `spring.data.mongodb.uri=${MONGODB_URI:mongodb://localhost:27017/portfolio}` — MongoDB URI
- `spring.profiles.active=dev` — active profile
- `cors.origin=http://127.0.0.1:3000,https://arshad-developer-portfolio.netlify.app` — allowed CORS origins

## Endpoints

| Method | Path | Description | Auth | Rate Limited |
|--------|------|-------------|------|--------------|
| POST | `/api/contact` | Submit contact form | No | Yes (per-IP) |
| GET | `/actuator/health` | Health check (Spring Boot Actuator) | No | No |

## CORS

`CorsConfig` maps `actuator/health` (note: typo, should be `actuator/health`) with allowed origins from `cors.origin` property, methods GET/POST/OPTIONS, credentials disabled.

## Rate Limiting

In-memory, per-IP, sliding window:
- `rate.limiter.maxRequests` (default 5)
- `rate.limiter.windowSeconds` (default 60)
- Stored in `ConcurrentHashMap<String, AtomicInteger>` + `ConcurrentHashMap<String, Instant>`
- Resets automatically when window expires
- Note: in-memory only — lost on restart, not shared across multiple instances

## Exception Handling (`GlobalExceptionHandler`)

- `ConstraintViolationException` → 400 Bad Request with field errors
- `IllegalArgumentException` / `NoSuchElementException` → 404 Not Found
- Generic `Exception` → 500 Internal Server Error

## Docker

Multi-stage build:
1. Builder: `maven:3.9.15-eclipse-temurin-21` — `mvn dependency:go-offline` then `mvn clean package -DskipTests`
2. Runtime: `eclipse-temurin:21-jre` — runs `app.jar`

## Tests (8 total, all passing)

- `RateLimiterServiceTest` (4) — allow up to max, reject beyond max, per-IP independence, window reset
- `ContactSubmissionServiceTest` (1) — submit saves entity and returns response
- `ContactSubmissionControllerTest` (2) — valid request → 201, invalid request → 400
- `GlobalExceptionHandlerTest` (1) — constraint violation → 400

## Known Issues / Limitations

1. CORS path typo: `actautor/health` should be `actuator/health`
2. Rate limiting is in-memory (not distributed/Redis-backed)
3. Only POST endpoint exists; no GET to list submissions
4. No MongoDB indexes defined
5. `.env` is gitignored; real credentials must be provided via environment
