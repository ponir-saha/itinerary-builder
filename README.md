# Itinerary Builder

Full-stack itinerary operations app using Angular, Spring Boot, and PostgreSQL.

## Stack

- Frontend: Angular standalone components, route guards, reactive forms
- Backend: Java 21, Spring Boot 3, Spring Security JWT, Spring Data JPA, Flyway
- Database: PostgreSQL
- Local services: Docker Compose, MailHog for email testing

## Run Locally

Recommended one-command startup:

```bash
./run-app.sh
```

This starts the full Docker stack and opens Chrome at `http://localhost:3000`.

Useful script commands:

```bash
./run-app.sh status
./run-app.sh logs
./run-app.sh stop
./run-app.sh restart
./run-app.sh down
```

Equivalent Docker command:

```bash
docker compose up -d --build backend frontend
```

Open:

- App frontend: http://localhost:3000
- Full-Docker alternate frontend: http://localhost:8081
- Backend API: http://localhost:9090/api
- PostgreSQL from host tools: `localhost:5433`
- MailHog inbox: http://localhost:8082

For ngrok, expose the Docker frontend directly:

```bash
ngrok http 3000
```

The frontend container proxies `/api` and `/ws` to the Spring Boot backend on port `9090`, so chat, login, file upload, and PDFs use the same ngrok domain without a separate proxy.

Seeded super admin:

- Email: `superadmin@itinerary.local`
- Password: `ChangeMe123!`

Seeded demo agents:

- Agent One: `agent1@itinerary.local` / `Agent123!` / 10% margin
- Agent Two: `agent2@itinerary.local` / `Agent123!` / 12% margin

Seeded demo inventory:

- Thailand cities: Bangkok, Phuket, Chiang Mai
- Each demo city has 5 hotels with star ratings, 5 tours, and 5 transport options
- Agents can filter hotels by city and star rating while building a multi-city itinerary
- Saved versions can download itinerary, voucher, and invoice PDFs

## Run From IntelliJ IDEA

Use this flow when you want to run the backend/frontend from IDEA instead of running the full app in Docker.

1. Open the project folder in IDEA: `/Users/ponirsaha/IdeaProjects/itinerary-builder`
2. Start Docker Desktop.
3. In IDEA, run `1 Start Docker Dependencies`.
   - This starts PostgreSQL, OpenSearch, and MailHog.
   - It also stops the Docker backend/frontend containers so ports `9090` and `4200` are free for IDEA.
4. Run `2 Backend Spring Boot Local`.
   - Backend opens at `http://localhost:9090/api`.
5. Run `3 Frontend Angular Local`.
   - Frontend opens at `http://localhost:4200`.
6. Run `4 Open Chrome Local App`, or open Chrome manually at `http://localhost:4200`.

If the run configurations do not appear in IDEA, run the same scripts from the IDEA terminal:

```bash
./scripts/idea-deps-up.sh
./scripts/start-backend-local.sh
./scripts/start-frontend-local.sh
./scripts/open-chrome.sh
```

If backend fails with “port 9090 already in use”, stop the Docker backend:

```bash
docker compose stop backend frontend
```

## Development Commands

Backend:

```bash
cd backend
mvn test
DB_URL=jdbc:postgresql://localhost:5433/itinerary_builder mvn spring-boot:run
```

Frontend:

```bash
cd frontend
npm install
npm start
```

## Production Deployment

Local `docker compose up` (see above) uses safe development defaults baked into `docker-compose.yml` — no extra setup needed.

For a real deployment:

1. Copy `.env.example` to `.env` and fill in real values (DB password, `JWT_SECRET`, seeded-account passwords, allowed CORS origins). Never commit `.env`.
2. Run the backend with `SPRING_PROFILES_ACTIVE=prod`. The `prod` profile (`backend/src/main/resources/application-prod.yml`) removes every insecure fallback default — the app fails fast at startup if `JWT_SECRET`, `SUPER_ADMIN_PASSWORD`, `AGENT_ONE_PASSWORD`, `AGENT_TWO_PASSWORD`, or `DB_PASSWORD` is unset — and disables verbose SQL logging.
3. Layer `docker-compose.prod.yml` on top of `docker-compose.yml` to add OpenSearch: `docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build`.
4. Health check: `GET /actuator/health` (and the existing `GET /api/health`).

Known gap: `docker-compose.prod.yml` runs OpenSearch with `DISABLE_SECURITY_PLUGIN: "true"` (no auth on the search index). Fine for a private network, but if OpenSearch is reachable beyond the app's own containers, put it behind a network boundary or enable the security plugin before going live — that's a larger OpenSearch config change and isn't handled by this repo out of the box.

## Core Workflows

- Super admin creates admins and can change agent margin percentages.
- Admins and super admins create countries, cities, hotels, tours, transports, and agents.
- Admin edit/delete catalog actions become change requests.
- Super admins approve or reject change requests.
- Agents create/search clients and build itinerary versions.
- Every itinerary version snapshots supplier price, exchange rate, agent margin, and selling total.
- Admins update manual payment status.
- PDF itineraries can be downloaded and emailed through MailHog or configured SMTP.
