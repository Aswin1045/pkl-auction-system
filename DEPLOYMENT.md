# Deployment Guide — Render

This project ships with a complete [`render.yaml`](render.yaml) Blueprint covering all four required services:

1. **`pkl-ai-auction-db`** — Managed PostgreSQL database
2. **`pkl-ai-auction-ml`** — Python FastAPI ML microservice (Docker Web Service)
3. **`pkl-ai-auction-backend`** — Java 21 Spring Boot backend (Docker Web Service)
4. **`pkl-ai-auction-web`** — React + Vite frontend (Static Site)

---

## Step-by-Step Render Deployment

1. **Push to GitHub**: Ensure the entire `prokabadi/` repository (including `render.yaml`) is pushed to your GitHub repo.
2. **Create Blueprint on Render**:
   - In the Render Dashboard, click **New → Blueprint**.
   - Connect your GitHub repository and select the branch.
   - Render detects `render.yaml` and provisions PostgreSQL, the ML service, the Spring Boot backend, and the React Static Site.
3. **Configure JDBC `DATABASE_URL`**:
   - Render's managed Postgres exposes a `postgres://...` URL, whereas Spring Boot / JDBC requires:
     ```
     jdbc:postgresql://<internal-db-host>:5432/pklauction
     ```
   - Set `DATABASE_URL` on `pkl-ai-auction-backend` to that JDBC string. `DB_USERNAME` and `DB_PASSWORD` are automatically wired from the database resource.
4. **Verify Cross-Service URLs**:
   - `pkl-ai-auction-backend`: set `ML_SERVICE_URL` to the deployed `pkl-ai-auction-ml` URL and `CORS_ALLOWED_ORIGINS` to your deployed `pkl-ai-auction-web` URL.
   - `pkl-ai-auction-web`: set `VITE_API_BASE_URL` to your deployed `pkl-ai-auction-backend` URL (no trailing slash) and trigger a rebuild.
5. **Apply PostgreSQL Schema** (optional if relying on Hibernate `ddl-auto=update`):
   ```bash
   psql "$EXTERNAL_DATABASE_URL" -f backend/src/main/resources/db/migration/V1__init_schema.sql
   ```

---

## Health Checks

| Service | Endpoint | Expected |
|---|---|---|
| FastAPI ML | `GET /health` | `{"status":"UP","service":"pkl-ml-service",...}` |
| Spring Boot | `GET /api/health` | `{"status":"UP","service":"pkl-ai-auction-backend",...}` |
| Actuator | `GET /actuator/health` | `{"status":"UP"}` |
| Swagger UI | `GET /swagger-ui.html` | Interactive OpenAPI docs |

---

## Security Checklist Before Going Live

- Rotate `JWT_SECRET` (Render generates a secure value via `generateValue: true`).
- Disable or change default seeded admin password after initial login.
- Restrict `CORS_ALLOWED_ORIGINS` strictly to your frontend domain (do not leave `*` in production).
- Never commit `.env` files, database passwords, or API tokens to Git.

---

## Render Free-Tier Limitations & Upgrade Notes

| Component | Free-Tier Limitation | Recommended Paid Tier for Production |
|---|---|---|
| **Web Services (Backend + ML)** | Spins down after ~15 min of inactivity; cold starts take 30–90 seconds. 512 MB RAM is tight for JVM + XGBoost together. | **Starter** (512 MB–1 GB RAM, always-on) for zero cold starts and smooth WebSocket sessions. |
| **PostgreSQL** | Free Render Postgres expires after 30 days (limited storage/connections). | **Basic-256MB** or higher for persistent, backed-up production storage. |
| **Static Site (Frontend)** | Always free with global CDN and HTTPS. | Free tier is sufficient. |
| **WebSocket Connections** | Work on Render HTTPS, though idle sleep resets active auction sockets. | Always-on backend prevents mid-auction disconnects. |

