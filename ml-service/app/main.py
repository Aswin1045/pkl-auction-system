import os
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware

from app.models import PklMlEngine
from app.schemas import (
    ModelInfoResponse,
    PerformancePredictionResponse,
    PlayerFeatureInput,
    PricePredictionResponse,
    RecommendPlayersRequest,
    RecommendPlayersResponse,
)

app = FastAPI(
    title="PKL AI Auction — ML Microservice",
    version="1.0.0",
    description=(
        "Independent FastAPI microservice for Pro Kabaddi auction price prediction "
        "(Linear/Ridge, Random Forest, XGBoost), performance forecasting, and "
        "AI player-to-team recommendations."
    ),
)

allowed_origins = os.getenv("CORS_ALLOWED_ORIGINS", "*").split(",")
app.add_middleware(
    CORSMiddleware,
    allow_origins=[o.strip() for o in allowed_origins if o.strip()],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

engine = PklMlEngine()


@app.get("/health")
def health():
    return {
        "status": "UP",
        "service": "pkl-ml-service",
        "best_model": engine.metadata.get("best_price_model"),
        "verified_samples": engine.metadata.get("sample_size_verified_prices"),
    }


@app.get("/model-info", response_model=ModelInfoResponse)
def model_info():
    return engine.get_model_info()


@app.post("/predict/price", response_model=PricePredictionResponse)
def predict_price(player: PlayerFeatureInput):
    try:
        return engine.predict_price(player)
    except Exception as exc:
        raise HTTPException(status_code=500, detail=f"Price prediction failed: {exc}") from exc


@app.post("/predict/performance", response_model=PerformancePredictionResponse)
def predict_performance(player: PlayerFeatureInput):
    try:
        return engine.predict_performance(player)
    except Exception as exc:
        raise HTTPException(
            status_code=500, detail=f"Performance prediction failed: {exc}"
        ) from exc


@app.post("/recommend/players", response_model=RecommendPlayersResponse)
def recommend_players(request: RecommendPlayersRequest):
    try:
        return engine.recommend_players(request)
    except Exception as exc:
        raise HTTPException(
            status_code=500, detail=f"Player recommendation failed: {exc}"
        ) from exc


@app.post("/train", response_model=ModelInfoResponse)
def retrain_models():
    engine.retrain()
    return engine.get_model_info()

