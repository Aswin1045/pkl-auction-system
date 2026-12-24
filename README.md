# PKL AI Auction — Intelligent Pro Kabaddi Player Auction Platform

A complete, full-stack **Pro Kabaddi League (PKL)** live player auction platform combining a real-time **Spring Boot (Java 21)** transactional bidding engine, a **Python FastAPI** Machine Learning microservice, **PostgreSQL**, and a dark-navy/orange/electric-blue **React + Vite + Tailwind + Recharts** broadcast UI.

---

## Key Features

1. **Live Auction Broadcast Room (`/auction`)**: WebSocket (STOMP/SockJS) real-time bidding with countdown timer, prominent player portrait / safe fallback avatar, statistics, rating bars, performance charts, AI predicted price, strengths/weaknesses, team purse tracker, and recent bid history.
2. **Strict Winner Integrity (2 Distinct Modes)**:
   - **Mode 1 — Real Auction Winner (`REAL_AUCTION`)**: Pessimistically locked database transactions guarantee the **highest valid bid strictly wins**. Ratings and AI never override valid bids.
   - **Mode 2 — AI Team Suitability (`AI_RECOMMENDATION`)**: Separate 0–100 recommendation score considering positional needs, remaining purse, squad balance, and player rating.
   - **Optional AI Draft Mode (`AI_DRAFT`)**: Disabled by default; admins can explicitly enable it per auction to auto-assign a player to the highest-ranked eligible team.
3. **Transparent Rating Engine**: Position-specific normalized formulas (0–100) for Raiders, Defenders, and All-Rounders with admin-configurable weights (`/admin/config`) and live formula breakdown display.
4. **Python ML Microservice (`ml-service/`)**:
   - **Price Prediction**: Ridge Linear Regression, Random Forest Regressor, and XGBoost Regressor (with scikit-learn `GradientBoostingRegressor` fallback if `xgboost` is absent locally), MAE/RMSE/R², uncertainty ranges, feature importance, and honest sample-size disclosures.
   - **Performance Prediction**: 22-match season projections adjusted by age curve and consistency.
   - **AI Recommendation Engine**: Ranked player suggestions per team with explanations.
5. **12 PKL Franchises & Squad Management**: Tamil Thalaivas, Patna Pirates, Jaipur Pink Panthers, Puneri Paltan, U Mumba, Bengaluru Bulls, Bengal Warriorz, Telugu Titans, Haryana Steelers, Gujarat Giants, Dabang Delhi K.C., and UP Yoddhas.
6. **15 Full Pages**: Landing, Login/Register, Dashboard, Player Database, Player Profile, Rating Analysis, AI Price Prediction, AI Recommendations, Live Auction Room, Team Management, Team Squad, Auction History, Auction Results, Admin Dashboard, and Auction Configuration.

---

## Project Structure

```
prokabadi/
├── backend/       # Java 21 + Spring Boot 3.4.4 + JWT + STOMP WebSocket + JPA
├── ml-service/    # Python FastAPI + Scikit-learn + XGBoost + Joblib
├── frontend/      # React 18 + Vite + Tailwind CSS + Recharts + STOMP.js
├── docs/          # ARCHITECTURE.md & DATASETS.md (verified Kaggle/photo provenance)
├── docker-compose.yml
├── render.yaml    # Render Blueprint (Static Site, Spring Boot, FastAPI, Postgres)
└── DEPLOYMENT.md
```

---

## Local Quick Start (All 3 Services)

### Option A: Docker Compose (Recommended with PostgreSQL 16)
```bash
docker compose up --build
```
- Frontend: http://localhost:5173
- Backend API & Swagger UI: http://localhost:8080/swagger-ui.html
- FastAPI ML Docs: http://localhost:8000/docs

### Option B: Run Individually Without Docker

1. **ML Microservice (`ml-service/`)**:
```bash
cd ml-service
pip install -r requirements.txt
python -m app.train
uvicorn app.main:app --port 8000
```

2. **Backend (`backend/`)** (uses embedded H2 in PostgreSQL compatibility mode under default `dev` profile):
```bash
cd backend
mvn spring-boot:run
```

3. **Frontend (`frontend/`)**:
```bash
cd frontend
npm install
npm run dev
```

---

## Default Dev Credentials (Seeded)

| Role | Email | Password |
|---|---|---|
| **Admin (Auctioneer)** | `admin@pklauction.ai` | `Admin@123` |
| **Team Owner (Tamil Thalaivas)** | `owner@tamilthalaivas.demo` | `Owner@123` |

> Never use seeded demo credentials in production. Set strong `JWT_SECRET`, database credentials, and update passwords before deploying publicly.

---

## Running Tests

```bash
# Python ML tests
cd ml-service && python -m pytest -v

# Java Spring Boot integration tests (seed, JWT, rating engine, live bidding rules, winner integrity)
cd backend && mvn test

# Frontend production build check
cd frontend && npm run build
```

---

## Documentation
- [Architecture Overview](docs/ARCHITECTURE.md)
- [Kaggle Datasets, Photo Licensing & Provenance](docs/DATASETS.md)
- [Render Deployment Guide](DEPLOYMENT.md)

