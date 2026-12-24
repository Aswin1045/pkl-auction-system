from __future__ import annotations

import json
from datetime import datetime, timezone
from pathlib import Path
from typing import Dict, List, Tuple

import joblib
import numpy as np
import pandas as pd
from sklearn.ensemble import GradientBoostingRegressor, RandomForestRegressor
from sklearn.linear_model import Ridge
from sklearn.metrics import mean_absolute_error, mean_squared_error, r2_score
from sklearn.model_selection import KFold, cross_val_predict
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler

from app.data_loader import (
    ARTIFACTS_DIR,
    FEATURE_COLUMNS,
    build_feature_dict,
    categorize_performance,
    compute_transparent_ratings_row,
    load_curated_dataset,
)
from app.schemas import (
    CandidatePlayerInput,
    FeatureImportanceItem,
    ModelInfoResponse,
    ModelMetric,
    PerformancePredictionResponse,
    PlayerFeatureInput,
    PricePredictionResponse,
    RecommendPlayersRequest,
    RecommendPlayersResponse,
    RecommendedPlayerItem,
)

try:
    from xgboost import XGBRegressor

    XGBOOST_AVAILABLE = True
except Exception:  # pragma: no cover - fallback when xgboost wheel unavailable
    XGBRegressor = None
    XGBOOST_AVAILABLE = False

PRICE_MODEL_PATH = ARTIFACTS_DIR / "price_models.joblib"
METADATA_PATH = ARTIFACTS_DIR / "model_metadata.json"


def _evaluate_cv(model, X: pd.DataFrame, y: pd.Series) -> Tuple[float, float, float]:
    n_splits = min(5, max(2, len(X) // 3))
    cv = KFold(n_splits=n_splits, shuffle=True, random_state=42)
    preds = cross_val_predict(model, X, y, cv=cv)
    mae = float(mean_absolute_error(y, preds))
    rmse = float(np.sqrt(mean_squared_error(y, preds)))
    r2 = float(r2_score(y, preds)) if len(y) >= 3 else 0.0
    return round(mae, 2), round(rmse, 2), round(r2, 4)


def train_and_persist_models() -> dict:
    """Train Linear (Ridge), Random Forest, and XGBoost (or GBR fallback) on verified prices."""
    ARTIFACTS_DIR.mkdir(parents=True, exist_ok=True)
    df = load_curated_dataset()
    verified_df = df[df["has_verified_auction_price"] == True].copy()

    sample_total = len(df)
    sample_verified = len(verified_df)

    # Use verified public Season 11 auction prices strictly as supervised target
    train_df = verified_df if sample_verified >= 10 else df.copy()
    X = train_df[FEATURE_COLUMNS].fillna(0.0)
    y = train_df["historical_auction_price_lakhs"].astype(float)

    candidates = {
        "LinearRegression": Pipeline(
            [("scaler", StandardScaler()), ("model", Ridge(alpha=5.0))]
        ),
        "RandomForestRegressor": RandomForestRegressor(
            n_estimators=200, max_depth=6, random_state=42, min_samples_leaf=2
        ),
    }

    if XGBOOST_AVAILABLE:
        candidates["XGBoostRegressor"] = XGBRegressor(
            n_estimators=120,
            max_depth=3,
            learning_rate=0.06,
            subsample=0.85,
            colsample_bytree=0.85,
            random_state=42,
            objective="reg:squarederror",
        )
        xgb_note = "Trained with native XGBoostRegressor."
    else:
        candidates["XGBoostRegressor"] = GradientBoostingRegressor(
            n_estimators=120, max_depth=3, learning_rate=0.06, random_state=42
        )
        xgb_note = (
            "xgboost package not installed in current environment; using scikit-learn "
            "GradientBoostingRegressor fallback for this slot."
        )

    fitted_models = {}
    metrics: List[dict] = []

    for name, estimator in candidates.items():
        mae, rmse, r2 = _evaluate_cv(estimator, X, y)
        estimator.fit(X, y)
        fitted_models[name] = estimator
        notes = None
        if name == "XGBoostRegressor":
            notes = xgb_note
        elif name == "LinearRegression":
            notes = "Regularized Ridge linear regression with StandardScaler."
        metrics.append(
            {
                "model_name": name,
                "mae": mae,
                "rmse": rmse,
                "r2": r2,
                "available": True if name != "XGBoostRegressor" else XGBOOST_AVAILABLE,
                "notes": notes,
            }
        )

    best_model = min(metrics, key=lambda m: m["rmse"])["model_name"]

    rf = fitted_models["RandomForestRegressor"]
    importances = sorted(
        [
            {"feature": col, "importance": round(float(val), 4)}
            for col, val in zip(FEATURE_COLUMNS, rf.feature_importances_)
        ],
        key=lambda item: item["importance"],
        reverse=True,
    )

    honesty_notice = (
        f"Models trained on {sample_verified} publicly reported PKL Season 11 auction sale labels "
        f"(total curated catalog: {sample_total} players). Because {sample_verified} rows is a small "
        "sample, cross-validated metrics reflect directional valuation estimates rather than "
        "production-grade historical accuracy. Import larger Kaggle auction datasets via "
        "ml-service/scripts/preprocess_kaggle.py to improve generalization."
    )

    bundle = {
        "models": fitted_models,
        "feature_columns": FEATURE_COLUMNS,
        "best_model": best_model,
    }
    joblib.dump(bundle, PRICE_MODEL_PATH)

    metadata = {
        "status": "READY",
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "xgboost_available": XGBOOST_AVAILABLE,
        "sample_size_total": sample_total,
        "sample_size_verified_prices": sample_verified,
        "best_price_model": best_model,
        "price_models": metrics,
        "feature_columns": FEATURE_COLUMNS,
        "feature_importance": importances,
        "data_honesty_notice": honesty_notice,
    }
    METADATA_PATH.write_text(json.dumps(metadata, indent=2), encoding="utf-8")
    return metadata


class PklMlEngine:
    def __init__(self) -> None:
        self.models: Dict[str, object] = {}
        self.metadata: dict = {}
        self._load_or_train()

    def _load_or_train(self) -> None:
        if not PRICE_MODEL_PATH.exists() or not METADATA_PATH.exists():
            self.metadata = train_and_persist_models()
        else:
            self.metadata = json.loads(METADATA_PATH.read_text(encoding="utf-8"))
        bundle = joblib.load(PRICE_MODEL_PATH)
        self.models = bundle["models"]

    def retrain(self) -> dict:
        self.metadata = train_and_persist_models()
        bundle = joblib.load(PRICE_MODEL_PATH)
        self.models = bundle["models"]
        return self.metadata

    def get_model_info(self) -> ModelInfoResponse:
        return ModelInfoResponse(**self.metadata)

    def _formula_valuation(self, player: PlayerFeatureInput, rating: float) -> float:
        """Transparent rule-based fallback valuation when supervised labels are absent."""
        age_factor = 1.15 if 22 <= player.age <= 27 else (0.95 if player.age <= 30 else 0.78)
        pos_multiplier = {"ALL_ROUNDER": 1.12, "RAIDER": 1.05, "DEFENDER": 0.96}.get(
            player.position, 1.0
        )
        rating_component = max(0.0, (rating - 50.0)) * 3.1
        base = max(player.base_price_lakhs, rating_component * age_factor * pos_multiplier)
        if player.previous_auction_price_lakhs:
            base = 0.65 * base + 0.35 * player.previous_auction_price_lakhs
        return round(max(player.base_price_lakhs, min(260.0, base)), 2)

    def predict_price(self, player: PlayerFeatureInput) -> PricePredictionResponse:
        raw = player.model_dump()
        rating_calc = compute_transparent_ratings_row(pd.Series(raw))
        overall_rating = (
            player.overall_rating
            if player.overall_rating is not None
            else rating_calc["overall_rating"]
        )
        raw["overall_rating"] = overall_rating
        features = build_feature_dict(raw)
        X = pd.DataFrame([features])[FEATURE_COLUMNS]

        breakdown: Dict[str, float] = {}
        for name, model in self.models.items():
            pred = float(model.predict(X)[0])
            # Blend carefully against base price floor
            breakdown[name] = round(max(player.base_price_lakhs, min(280.0, pred)), 2)

        use_supervised = self.metadata.get("sample_size_verified_prices", 0) >= 10
        if use_supervised and breakdown:
            # Weighted ensemble favoring tree models with linear stability check
            rf_p = breakdown.get("RandomForestRegressor", 0.0)
            xgb_p = breakdown.get("XGBoostRegressor", rf_p)
            lin_p = breakdown.get("LinearRegression", rf_p)
            ensemble_pred = 0.45 * rf_p + 0.35 * xgb_p + 0.20 * lin_p

            if player.previous_auction_price_lakhs:
                ensemble_pred = 0.78 * ensemble_pred + 0.22 * player.previous_auction_price_lakhs

            spread = float(np.std(list(breakdown.values()))) if len(breakdown) > 1 else 15.0
            cv_rmse = min(m["rmse"] for m in self.metadata["price_models"])
            uncertainty = round(max(12.0, 0.55 * spread + 0.35 * cv_rmse), 2)
            prediction_mode = "SUPERVISED_ENSEMBLE"
        else:
            ensemble_pred = self._formula_valuation(player, overall_rating)
            uncertainty = round(max(10.0, ensemble_pred * 0.22), 2)
            prediction_mode = "ESTIMATED_VALUATION"

        predicted = round(max(player.base_price_lakhs, min(280.0, ensemble_pred)), 2)
        low = round(max(player.base_price_lakhs, predicted - uncertainty), 2)
        high = round(min(300.0, predicted + uncertainty), 2)

        return PricePredictionResponse(
            player_id=player.player_id,
            player_name=player.player_name,
            predicted_price_lakhs=predicted,
            price_range_low_lakhs=low,
            price_range_high_lakhs=high,
            uncertainty_std_lakhs=uncertainty,
            best_model=self.metadata.get("best_price_model", "RandomForestRegressor"),
            prediction_mode=prediction_mode,
            model_breakdown=breakdown,
            model_metrics=[ModelMetric(**m) for m in self.metadata.get("price_models", [])],
            feature_importance=[
                FeatureImportanceItem(**f) for f in self.metadata.get("feature_importance", [])[:10]
            ],
            sample_size=self.metadata.get("sample_size_verified_prices", 0),
            data_honesty_notice=self.metadata.get("data_honesty_notice", ""),
        )

    def predict_performance(self, player: PlayerFeatureInput) -> PerformancePredictionResponse:
        raw = player.model_dump()
        ratings = compute_transparent_ratings_row(pd.Series(raw))
        overall = (
            player.overall_rating if player.overall_rating is not None else ratings["overall_rating"]
        )

        # Typical PKL league-stage season is ~22 matches
        season_matches = 22.0
        # Age curve adjustment
        if player.age <= 24:
            age_delta = 1.05
        elif player.age <= 28:
            age_delta = 1.02
        elif player.age <= 31:
            age_delta = 0.96
        else:
            age_delta = 0.89

        consistency_factor = 0.85 + 0.30 * (player.consistency_rating / 100.0)
        multiplier = age_delta * consistency_factor

        exp_raid_pm = round(max(0.0, player.average_raid_points * multiplier), 2)
        exp_tackle_pm = round(max(0.0, player.average_tackle_points * multiplier), 2)
        exp_raid_season = round(exp_raid_pm * season_matches, 1)
        exp_tackle_season = round(exp_tackle_pm * season_matches, 1)

        projected_overall = round(min(100.0, max(35.0, overall * (0.94 + 0.08 * age_delta))), 1)
        category = categorize_performance(projected_overall)

        return PerformancePredictionResponse(
            player_id=player.player_id,
            player_name=player.player_name,
            expected_raid_points_per_season=exp_raid_season,
            expected_tackle_points_per_season=exp_tackle_season,
            expected_raid_points_per_match=exp_raid_pm,
            expected_tackle_points_per_match=exp_tackle_pm,
            expected_overall_score=projected_overall,
            performance_category=category,
            confidence_note=(
                "Projected for a standard 22-match PKL league stage using career averages, "
                "age curve, and consistency adjustment (statistical projection)."
            ),
        )

    def recommend_players(self, request: RecommendPlayersRequest) -> RecommendPlayersResponse:
        team = request.team
        results: List[RecommendedPlayerItem] = []

        # Calculate relative position gaps
        def need_ratio(current: int, target: int) -> float:
            return max(0.0, (target - current) / max(1, target))

        needs = {
            "RAIDER": need_ratio(team.raider_count, team.target_raiders),
            "DEFENDER": need_ratio(team.defender_count, team.target_defenders),
            "ALL_ROUNDER": need_ratio(team.all_rounder_count, team.target_all_rounders),
        }
        slots_left = max(1, team.max_squad_size - team.squad_size)

        for cand in request.candidates:
            ratings = compute_transparent_ratings_row(pd.Series(cand.model_dump()))
            overall = cand.overall_rating if cand.overall_rating is not None else ratings["overall_rating"]
            est_price = (
                cand.predicted_price_lakhs
                if cand.predicted_price_lakhs is not None
                else self.predict_price(cand).predicted_price_lakhs
            )

            # 1. Rating quality (35%)
            rating_score = min(100.0, max(0.0, overall))

            # 2. Position need (30%)
            pos_gap = needs.get(cand.position, 0.3)
            pos_score = min(100.0, 25.0 + pos_gap * 75.0)
            if pos_gap >= 0.6:
                pos_label = "High"
            elif pos_gap >= 0.25:
                pos_label = "Medium"
            else:
                pos_label = "Low"

            # 3. Budget fit (25%)
            remaining = team.remaining_purse_lakhs
            if est_price > remaining:
                budget_score = 5.0
                budget_label = "Over Budget"
            else:
                ratio = est_price / max(1.0, remaining)
                avg_budget_per_slot = remaining / slots_left
                if ratio <= 0.35 and est_price <= avg_budget_per_slot * 1.9:
                    budget_score = 96.0
                    budget_label = "Excellent"
                elif ratio <= 0.60:
                    budget_score = 80.0
                    budget_label = "Good"
                elif ratio <= 0.85:
                    budget_score = 58.0
                    budget_label = "Tight"
                else:
                    budget_score = 32.0
                    budget_label = "Risky"

            # 4. Consistency / value efficiency (10%)
            value_ratio = overall / max(15.0, est_price)
            efficiency_score = min(100.0, value_ratio * 60.0)

            total = (
                0.35 * rating_score
                + 0.30 * pos_score
                + 0.25 * budget_score
                + 0.10 * efficiency_score
            )
            total = round(min(100.0, max(0.0, total)), 1)

            explanation = (
                f"{cand.player_name} ({cand.position.replace('_', ' ').title()}, rating {overall:.1f}/100) "
                f"addresses a {pos_label.lower()} positional requirement for {team.team_name}. "
                f"Estimated price ₹{est_price:.1f}L vs remaining purse ₹{remaining:.1f}L "
                f"({budget_label.lower()} budget fit)."
            )

            results.append(
                RecommendedPlayerItem(
                    player_id=cand.player_id,
                    player_name=cand.player_name,
                    position=cand.position,
                    overall_rating=round(overall, 1),
                    estimated_price_lakhs=round(est_price, 2),
                    recommendation_score=total,
                    budget_fit=budget_label,
                    position_need=pos_label,
                    explanation=explanation,
                    score_breakdown={
                        "rating_component": round(rating_score, 1),
                        "position_need_component": round(pos_score, 1),
                        "budget_fit_component": round(budget_score, 1),
                        "value_efficiency_component": round(efficiency_score, 1),
                    },
                )
            )

        results.sort(key=lambda r: r.recommendation_score, reverse=True)
        return RecommendPlayersResponse(
            team_id=team.team_id,
            team_name=team.team_name,
            recommendations=results[: request.top_k],
        )

