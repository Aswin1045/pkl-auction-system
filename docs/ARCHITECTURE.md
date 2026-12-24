# PKL AI Auction — System Architecture

## Overview

PKL AI Auction is a full-stack, real-time Pro Kabaddi Player Auction platform built with a three-service architecture backed by PostgreSQL:

1. **Frontend (`frontend/`)**: React + Vite + Tailwind CSS + Recharts + STOMP/SockJS WebSocket client. Styled as a professional dark-navy / black / orange / electric-blue sports auction broadcast suite.
2. **Core Backend (`backend/`)**: Java 21 + Spring Boot 3.4.4 REST & WebSocket (STOMP) server with Spring Security (JWT), Spring Data JPA, transactional bidding engine, configurable rating engine, and separate AI team-suitability / draft service.
3. **ML Microservice (`ml-service/`)**: Python 3.11+ FastAPI service hosting three independent ML modules:
   - **Auction Price Prediction** (Linear Regression, Random Forest Regressor, XGBoost Regressor with MAE/RMSE/R², prediction intervals, uncertainty, and feature importance).
   - **Player Performance Prediction** (expected raid points, tackle points, overall score, and performance category).
   - **AI Player Recommendation** (team-aware 0–100 recommendation score with transparent explanations).
4. **Database**: PostgreSQL 16 (production on Render & Docker Compose) with normalized schema covering 14+ tables, constraints, indexes, and Flyway-compatible SQL migrations (`V1__init_schema.sql`). For zero-dependency local evaluation without a running Postgres server, the Spring Boot `dev` profile supports H2 in PostgreSQL compatibility mode.

```mermaid
flowchart LR
    U[Browser / Team Owner / Admin] -->|HTTPS REST + WS/STOMP| FE[React + Vite Frontend]
    FE -->|/api/** + /ws-auction| BE[Spring Boot Backend Java 21]
    BE -->|JPA / JDBC| DB[(PostgreSQL 16)]
    BE -->|HTTP JSON| ML[FastAPI ML Service Python]
    ML -->|Joblib Artifacts| M[(Trained Models)]
```

## Separation of Real Auction vs. AI Recommendations

A core architectural invariant ensures **auction integrity**:

- **Mode 1 — Real Auction Winner**: Determined strictly inside a `@Transactional` backend method using pessimistic locking (`PESSIMISTIC_WRITE`) on the `AuctionPlayer` and `Team` rows. Only the highest valid bid (greater than base price / current bid + increment, within the team's remaining purse, before auction closure) wins. Player ratings and AI predictions **never** override the highest valid bid.
- **Mode 2 — AI Team Suitability / Recommendation**: Computed independently via `/api/ai/team-suitability` and `/api/ai/recommendation`. Ranks eligible teams (0–100) using squad balance, position scarcity, remaining purse fit, player rating, and predicted performance. Clearly badged as `AI_RECOMMENDATION` in all API payloads and UI views.
- **Optional AI Draft Mode**: When explicitly enabled by an admin via `/api/ai/draft-assignment`, assigns a player to the highest-ranked eligible team according to configured draft rules and records `decision_mode = AI_DRAFT` separately from `REAL_AUCTION` results.

## Provenance & Rating Transparency

Every player statistic, rating, and valuation carries an explicit `dataSource` label:

| Label | Meaning |
|-------|---------|
| `OFFICIALLY_SOURCED` | Verified public career / auction figures (e.g., PKL Season 11 public auction prices, career raid/tackle point totals). |
| `STATISTICALLY_CALCULATED` | Derived deterministically from stored player statistics using configurable position-specific weights. |
| `AI_PREDICTED` | Produced by the Python ML microservice (with model metrics & uncertainty). |
| `DEMONSTRATION_DATA` | Clearly flagged supplementary fields (e.g., granular unsuccessful raid splits or synthetic squad history) used when public granular data is unavailable. |

## Security Architecture

- Stateless JWT authentication (`Authorization: Bearer <token>`) with BCrypt password hashing.
- Role-based access control: `ROLE_ADMIN`, `ROLE_TEAM_OWNER`, `ROLE_VIEWER`.
- Admin-only mutations for player management, rating weight configuration, auction lifecycle controls, and AI draft execution.
- Secrets (`JWT_SECRET`, `DATABASE_URL`, `DB_PASSWORD`, `ML_SERVICE_URL`) injected strictly via environment variables — never hardcoded for production.
- CORS explicitly configured via `CORS_ALLOWED_ORIGINS`.

## Real-Time WebSocket Engine

- Endpoint: `/ws-auction` (STOMP over WebSocket with SockJS fallback).
- Topics:
  - `/topic/auction/{auctionId}` — player introductions, live bids, countdown sync, sold/unsold declarations, purse updates.
  - `/topic/notifications` — broadcast system alerts (new auction, sold announcement, rating recalculation).
- All state mutations go through authenticated REST endpoints (`/api/bids`, `/api/auctions/{id}/sell`, etc.), validated transactionally, persisted first, and then broadcast to subscribers.

