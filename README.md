# Anobyt Data Service

Backend of the Anobyt learning platform, served at `https://data.anobyt.in`: website content, student profiles, plans and payments, entitlements, mock tests, coding problems, projects, interviews, one-to-one support, workshops, doubts, career reviews, activity, requests and batches, and administration.

Java 17, Spring Boot 3.5, MongoDB. Login and roles come from the Anobyt Machine Token Service (`auth.anobyt.in`). Code runs in the existing compiler service (`api.anobyt.in`).

| Document | Content |
|---|---|
| [docs/PLATFORM.md](docs/PLATFORM.md) | Everything that was built: modules, rules, flows, data model, frontend guide, error codes |
| [docs/MCQ_API.md](docs/MCQ_API.md) | MCQs and tests that mix MCQs with coding problems: curl for every step |
| [docs/AUTH_SERVICE_CHANGES.md](docs/AUTH_SERVICE_CHANGES.md) | Required change in the auth service: super admin and role editing |
| [postman/](postman/anobyt-data-service.postman_collection.json) | Postman collection with a real example response for almost every request |

## Run it without any setup

```bash
./mvnw spring-boot:test-run
```

Starts the service on `http://localhost:8081` with a temporary MongoDB, simulated payments, and stand-ins for the auth and compiler services. All data is lost on exit. The first start downloads MongoDB.

- Swagger: `http://localhost:8081/swagger-ui.html`
- Access tokens: `http://localhost:9099/token?role=USER&name=Asha` (roles `USER`, `ADMIN`, `SUPER_ADMIN`)

**Postman:** import the collection, set the variable `baseUrl` to `http://localhost:8081`, run the folder *00 Login (local development)* and then the others from top to bottom.

## Run it with your own database and the real auth service

```bash
cp .env.example .env      # fill in
./mvnw spring-boot:run    # or: docker compose up --build  (includes a MongoDB)
```

## Test

```bash
./mvnw test
```

The tests start the real application with a temporary MongoDB and call it over HTTP. They never touch the database from `.env`.

## Configuration

All settings are environment variables. The defaults are in [application.yml](src/main/resources/application.yml).

| Variable | Meaning |
|---|---|
| `MONGODB_URI`, `MONGODB_DATABASE` | Database (default name `anobyt_data_service`) |
| `APP_ENVIRONMENT` | `production` refuses to start with simulated payments |
| `AUTH_ISSUER`, `AUTH_AUDIENCE`, `AUTH_JWKS_URI`, `AUTH_BASE_URL` | Auth service |
| `ADMIN_ACCESS_NEEDS_PAID_PLAN` | `true`: only users with an active paid plan may request admin access |
| `COMPILER_BASE_URL`, `COMPILER_API_KEY` | Compiler service. Without a key, problem submissions return 503 |
| `PAYMENT_PROVIDER` | `none`, `razorpay` or `mock` (local only) |
| `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` | Razorpay account |
| `CORS_ALLOWED_ORIGINS` | Comma-separated frontend origins |
| `RATE_LIMIT_PER_MINUTE` | Per user, or per IP address without login (default 240) |
| `UPGRADE_PRORATION` | `CREDIT_UNUSED` (default) or `NONE` |
| `BOOKING_CANCELLATION_NOTICE` | Latest free cancellation before a session (default `6h`) |
| `MAIL_ENABLED`, `MAIL_*` | E-mail notifications. Off = in-app only |
| `GOVERNMENT_IMPORT_KEY` | Lets `POST /api/v1/government/import` run with the header `X-Import-Key`. Empty: only super admins can start an import |
| `SWAGGER_ENABLED`, `JOBS_ENABLED`, `PORT` | `true`, `true`, `8081` |

## Deploy on the VPS (next to the auth service)

1. **DNS:** add an A record `data.anobyt.in` with the same address as `auth.anobyt.in`.
2. **MongoDB Atlas:** allow the server's IP address under Network Access.
3. **Code and settings:**
   ```bash
   git clone https://github.com/ShivamKumar-mnnit/anobyt_dataService.git ~/anobyt_dataService
   cd ~/anobyt_dataService
   cp deploy/production.env.example .env && chmod 600 .env && nano .env
   docker compose -f deploy/docker-compose.prod.yml up -d --build
   docker logs -f anobyt-data-service     # wait for "Started DataServiceApplication"
   ```
4. **HTTPS:** append [deploy/Caddyfile.snippet](deploy/Caddyfile.snippet) to `~/Anobyt-dataservice/deploy/Caddyfile` and reload Caddy.
5. **Check:** `curl https://data.anobyt.in/actuator/health`
6. **First settings** (as administrator): set the plan prices. They are seeded with 0, which means "not for sale yet".

The container is called `anobyt-data-service` because an older project on the server already uses the name `dataservice`. It may use up to 768 MB of memory.

**Update:** `git pull`, then the same `docker compose ... up -d --build`. **Roll back:** `git checkout <commit>` and build again. **Backups:** use the Atlas backup, or `mongodump --uri "$MONGODB_URI" --db anobyt_data_service`.

Run a single instance: the request limiter keeps its counters in memory.
