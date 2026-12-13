# Deployment Guide — Chem-Track Enterprise ERP (v3.0)

This guide explains how to run **Chem-Track** locally for development, deploy it with **Docker Compose + MySQL 8.0**, or host it on a production cloud platform.

---

## 1. Prerequisites
- **Option A (Docker Compose):** Docker Engine 24+ & Docker Compose v2
- **Option B (Manual / Bare Metal):**
  - Java 17 JDK (Eclipse Temurin recommended)
  - Apache Maven 3.9+
  - Node.js 20 LTS & npm 10+
  - MySQL 8.0 (optional in `dev`/`h2` local mode)

---

## 2. Quick Start with Docker Compose (Recommended)

1. **Create `.env` from the template:**
   ```bash
   cp .env.example .env
   ```
2. **Edit `.env` with strong secrets:**
   - Generate a 64-byte JWT secret:
     ```bash
     openssl rand -base64 48
     ```
   - Set `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `CHEMTRACK_JWT_SECRET`, and `CHEMTRACK_ADMIN_PASSWORD`.
3. **Start MySQL, Spring Boot Backend, and Nginx Frontend:**
   ```bash
   docker compose up --build -d
   ```
4. **Access the portals:**
   - **Web ERP Portal:** `http://localhost`
   - **Backend Health:** `http://localhost/actuator/health`
   - **OpenAPI / Swagger UI:** `http://localhost:8080/swagger-ui.html` (direct backend port)

---

## 3. Running Locally in Development (`dev` / H2 Profile)

For rapid UI/API testing without installing MySQL locally:

```bash
# Terminal 1 — Backend (uses file-based H2 in MySQL compatibility mode + demo dev users)
cd backend
export CHEMTRACK_ADMIN_USERNAME=Admin
export CHEMTRACK_ADMIN_PASSWORD=ReplaceMeDevPassword#123
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

```bash
# Terminal 2 — Frontend Vite Dev Server (proxies /api -> localhost:8080)
cd frontend
npm install
npm run dev
```

> **Note:** Outside `dev`/`h2`/`test` profiles, `EnvironmentValidator` blocks startup unless `CHEMTRACK_DB_URL`, `CHEMTRACK_DB_USER`, `CHEMTRACK_DB_PASSWORD`, and `CHEMTRACK_JWT_SECRET` are explicitly provided via environment variables.

---

## 4. Running Locally with MySQL 8.0

1. Create database `chem_track`:
   ```sql
   CREATE DATABASE IF NOT EXISTS chem_track;
   ```
2. Set environment variables (PowerShell example):
   ```powershell
   $env:CHEMTRACK_DB_URL="jdbc:mysql://localhost:3306/chem_track?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
   $env:CHEMTRACK_DB_USER="chemtrack_app"
   $env:CHEMTRACK_DB_PASSWORD="<your-db-password>"
   $env:CHEMTRACK_JWT_SECRET="<your-base64-secret>"
   $env:CHEMTRACK_ADMIN_USERNAME="Admin"
   $env:CHEMTRACK_ADMIN_PASSWORD="<your-admin-password>"
   ```
3. Start backend:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
   Flyway automatically executes:
   - `common/V1__baseline_schema.sql`
   - `common/V2__seed_reference_data.sql`
   - `mysql/V3__audit_log_immutability.sql` (`BEFORE UPDATE` & `BEFORE DELETE` protection triggers on `audit_logs`)

---

## 5. Cloud Production Checklist

Before exposing Chem-Track on a public domain (AWS ECS, Render, Railway, DigitalOcean):
1. **Terminate TLS (HTTPS)** at your reverse proxy / load balancer (Nginx, Caddy, Cloudflare, AWS ALB).
2. Set `CHEMTRACK_COOKIE_SECURE=true` so the `chemtrack_refresh` `httpOnly` cookie is sent only over HTTPS.
3. Restrict `CHEMTRACK_CORS_ORIGINS` strictly to your frontend origin (e.g., `https://erp.rpindustries.com`).
4. Disable Swagger UI if not required externally by setting `SPRINGDOC_SWAGGER_UI_ENABLED=false`.
5. Configure SMTP credentials (`CHEMTRACK_MAIL_HOST`, `CHEMTRACK_MAIL_USERNAME`, `CHEMTRACK_MAIL_PASSWORD`) to receive automated scheduled low-stock and expiry email alerts.
6. Back up MySQL daily (`mysqldump --single-transaction`) and store backups offsite.

---

## 6. Running Automated Tests & CI

- **Backend tests (Unit + H2 Integration + Flyway validation):**
  ```bash
  cd backend
  mvn test
  ```
- **Optional MySQL Testcontainers Integration Test (requires Docker running):**
  ```bash
  cd backend
  RUN_TESTCONTAINERS=true mvn test -Dtest=TestcontainersMySqlIntegrationTest
  ```
- **Frontend lint, Vitest unit tests & production build:**
  ```bash
  cd frontend
  npm run lint && npm test && npm run build
  ```
