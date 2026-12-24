from typing import Dict, List, Literal, Optional
from pydantic import BaseModel, Field


Position = Literal["RAIDER", "DEFENDER", "ALL_ROUNDER"]


class PlayerFeatureInput(BaseModel):
    player_id: Optional[int] = None
    player_name: Optional[str] = None
    age: int = Field(..., ge=16, le=45)
    position: Position
    matches_played: int = Field(0, ge=0)
    total_raid_points: float = Field(0, ge=0)
    total_tackle_points: float = Field(0, ge=0)
    successful_raids: float = Field(0, ge=0)
    unsuccessful_raids: float = Field(0, ge=0)
    successful_tackles: float = Field(0, ge=0)
    super_raids: float = Field(0, ge=0)
    super_tackles: float = Field(0, ge=0)
    raid_success_rate: float = Field(0, ge=0, le=100)
    tackle_success_rate: float = Field(0, ge=0, le=100)
    average_raid_points: float = Field(0, ge=0)
    average_tackle_points: float = Field(0, ge=0)
    consistency_rating: float = Field(70.0, ge=0, le=100)
    overall_rating: Optional[float] = Field(None, ge=0, le=100)
    base_price_lakhs: float = Field(20.0, ge=1)
    previous_auction_price_lakhs: Optional[float] = Field(None, ge=0)
    has_verified_auction_price: Optional[bool] = None


class ModelMetric(BaseModel):
    model_name: str
    mae: float
    rmse: float
    r2: float
    available: bool = True
    notes: Optional[str] = None


class FeatureImportanceItem(BaseModel):
    feature: str
    importance: float


class PricePredictionResponse(BaseModel):
    player_id: Optional[int] = None
    player_name: Optional[str] = None
    predicted_price_lakhs: float
    price_range_low_lakhs: float
    price_range_high_lakhs: float
    uncertainty_std_lakhs: float
    currency: str = "INR"
    unit: str = "LAKHS"
    best_model: str
    prediction_mode: Literal["SUPERVISED_ENSEMBLE", "ESTIMATED_VALUATION"]
    model_breakdown: Dict[str, float]
    model_metrics: List[ModelMetric]
    feature_importance: List[FeatureImportanceItem]
    sample_size: int
    data_honesty_notice: str
    provenance_label: str = "AI_PREDICTED"


class PerformancePredictionResponse(BaseModel):
    player_id: Optional[int] = None
    player_name: Optional[str] = None
    expected_raid_points_per_season: float
    expected_tackle_points_per_season: float
    expected_raid_points_per_match: float
    expected_tackle_points_per_match: float
    expected_overall_score: float
    performance_category: str
    confidence_note: str
    provenance_label: str = "AI_PREDICTED"


class TeamContextInput(BaseModel):
    team_id: int
    team_name: str
    remaining_purse_lakhs: float = Field(..., ge=0)
    initial_purse_lakhs: float = Field(500.0, ge=1)
    squad_size: int = Field(0, ge=0)
    max_squad_size: int = Field(18, ge=1)
    raider_count: int = Field(0, ge=0)
    defender_count: int = Field(0, ge=0)
    all_rounder_count: int = Field(0, ge=0)
    target_raiders: int = Field(6, ge=1)
    target_defenders: int = Field(7, ge=1)
    target_all_rounders: int = Field(3, ge=1)
    average_squad_rating: float = Field(0.0, ge=0, le=100)


class CandidatePlayerInput(PlayerFeatureInput):
    player_id: int
    player_name: str
    predicted_price_lakhs: Optional[float] = None


class RecommendPlayersRequest(BaseModel):
    team: TeamContextInput
    candidates: List[CandidatePlayerInput]
    top_k: int = Field(10, ge=1, le=50)


class RecommendedPlayerItem(BaseModel):
    player_id: int
    player_name: str
    position: Position
    overall_rating: float
    estimated_price_lakhs: float
    recommendation_score: float
    budget_fit: str
    position_need: str
    explanation: str
    score_breakdown: Dict[str, float]


class RecommendPlayersResponse(BaseModel):
    team_id: int
    team_name: str
    recommendations: List[RecommendedPlayerItem]
    provenance_label: str = "AI_RECOMMENDATION"
    disclaimer: str = (
        "AI recommendations indicate strategic fit only and never override valid live auction bids."
    )


class ModelInfoResponse(BaseModel):
    status: str
    trained_at: str
    xgboost_available: bool
    sample_size_total: int
    sample_size_verified_prices: int
    best_price_model: str
    price_models: List[ModelMetric]
    feature_columns: List[str]
    feature_importance: List[FeatureImportanceItem]
    data_honesty_notice: str

