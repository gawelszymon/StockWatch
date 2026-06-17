# Local Running Instructions

This project has 2 local run modes:

1. `Docker Compose` (fastest path for end-to-end local testing)
2. `Native` (Spring Boot + React started from your terminal)

## 1) Prerequisites

- Docker Desktop (or Docker Engine + Compose plugin)
- Node.js 20+
- Java 21
- Maven 3.9+

## 2) Quick Start With Docker Compose (recommended)

From project root:

```bash
docker compose up --build
```

Services:

- Frontend: `http://localhost:3000`
- Backend API: `http://localhost:8000`
- MySQL: `localhost:3306`

Stop:

```bash
docker compose down
```

Stop + delete DB volume:

```bash
docker compose down -v
```

## 3) Native Run (without containers)

## Backend (Spring Boot)

1. Start MySQL (local or container):
   - Docker option from root:
     - `docker compose up -d mysql`
2. Prepare env:

```bash
cp backend/.env.example backend/.env
```

3. Export env vars from `.env` and run:

```bash
cd backend
set -a
source .env
set +a
mvn spring-boot:run
```

Backend health:

```bash
curl http://localhost:8000/healthz
```

## Frontend

1. Configure env:

```bash
cp frontend/.env.example frontend/.env
```

2. Install and run:

```bash
cd frontend
npm install
npm run dev
```

Frontend URL:

- `http://localhost:5173`

## 4) Manual Functional Test

1. Open frontend (`localhost:3000` with docker compose or `localhost:5173` native)
2. Register user (email + password)
3. Search company (e.g. `AAPL`)
4. Add symbol to watchlist
5. Open `Show chart` in a new tab
6. Verify live price changes in dashboard (SSE stream updates every ~2s)
7. Logout and login again to verify session behavior

## 5) API Endpoints Implemented

- Auth:
  - `POST /api/v1/auth/register`
  - `POST /api/v1/auth/login`
  - `POST /api/v1/auth/refresh`
  - `POST /api/v1/auth/logout`
  - `GET /api/v1/auth/me`
- Watchlist:
  - `GET /api/v1/watchlists/me`
  - `POST /api/v1/watchlists/me/items`
  - `DELETE /api/v1/watchlists/me/items/{symbol}`
- Market data:
  - `GET /api/v1/companies/search?q=apple`
  - `GET /api/v1/markets/quotes?symbols=AAPL,MSFT`
  - `GET /api/v1/markets/charts/{symbol}?range=1D&interval=1m`
- SSE:
  - `GET /api/v1/stream/prices?symbols=AAPL,MSFT`

## 6) Notes

- Without `ALPHA_VANTAGE_API_KEY`, market search/quotes/charts use deterministic mock data.
- JPA schema is auto-managed in dev mode via `spring.jpa.hibernate.ddl-auto=update`.
- If you hit DB connection issues, validate:
  - MySQL is reachable on `3306`
  - `backend/.env` has correct `DATABASE_URL`, `DB_USERNAME`, `DB_PASSWORD`
