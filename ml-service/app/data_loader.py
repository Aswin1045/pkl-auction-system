from pathlib import Path
import pandas as pd
import numpy as np

BASE_DIR = Path(__file__).resolve().parent.parent
DATA_DIR = BASE_DIR / "data"
CURATED_CSV = DATA_DIR / "pkl_players_curated.csv"
ARTIFACTS_DIR = BASE_DIR / "artifacts"

POSITION_ORDER = ["RAIDER", "DEFENDER", "ALL_ROUNDER"]

FEATURE_COLUMNS = [
    "age",
    "pos_raider",
    "pos_defender",
    "pos_all_rounder",
    "matches_played",
    "total_raid_points",
    "total_tackle_points",
    "raid_success_rate",
    "tackle_success_rate",
    "average_raid_points",
    "average_tackle_points",
    "super_raids",
    "super_tackles",
    "consistency_rating",
    "overall_rating",
    "base_price_lakhs",
]


def compute_transparent_ratings_row(row: pd.Series) -> dict:
    """Position-specific normalized rating matching the Spring Boot backend formula."""
    matches = float(row.get("matches_played", 0) or 0)
    raid_sr = float(row.get("raid_success_rate", 0) or 0)
    tackle_sr = float(row.get("tackle_success_rate", 0) or 0)
    avg_raid = float(row.get("average_raid_points", 0) or 0)
    avg_tackle = float(row.get("average_tackle_points", 0) or 0)
    tot_raid = float(row.get("total_raid_points", 0) or 0)
    tot_tackle = float(row.get("total_tackle_points", 0) or 0)
    consistency = float(row.get("consistency_rating", 70) or 70)
    pos = str(row.get("position", "RAIDER")).upper()

    norm_raid_sr = min(100.0, max(0.0, (raid_sr / 75.0) * 100.0))
    norm_avg_raid = min(100.0, max(0.0, (avg_raid / 11.0) * 100.0))
    norm_tot_raid = min(100.0, max(0.0, (tot_raid / 1500.0) * 100.0))

    norm_tackle_sr = min(100.0, max(0.0, (tackle_sr / 68.0) * 100.0))
    norm_avg_tackle = min(100.0, max(0.0, (avg_tackle / 3.8) * 100.0))
    norm_tot_tackle = min(100.0, max(0.0, (tot_tackle / 500.0) * 100.0))

    norm_matches = min(100.0, max(0.0, (matches / 150.0) * 100.0))
    norm_consistency = min(100.0, max(0.0, consistency))

    raid_rating = (
        0.30 * norm_raid_sr
        + 0.25 * norm_avg_raid
        + 0.20 * norm_tot_raid
        + 0.15 * norm_consistency
        + 0.10 * norm_matches
    )
    defense_rating = (
        0.30 * norm_tackle_sr
        + 0.25 * norm_avg_tackle
        + 0.20 * norm_tot_tackle
        + 0.15 * norm_consistency
        + 0.10 * norm_matches
    )

    if pos == "RAIDER":
        overall = raid_rating
    elif pos == "DEFENDER":
        overall = defense_rating
    else:
        overall = (
            0.40 * raid_rating
            + 0.40 * defense_rating
            + 0.10 * norm_consistency
            + 0.10 * norm_matches
        )
        # Boost slightly for elite specialist all-rounders whose primary axis dominates
        dominant_boost = max(raid_rating, defense_rating) * 0.18
        overall = min(100.0, 0.85 * overall + dominant_boost)

    return {
        "raid_rating": round(raid_rating, 2),
        "defense_rating": round(defense_rating, 2),
        "overall_rating": round(overall, 2),
    }


def load_curated_dataset(csv_path: Path = CURATED_CSV) -> pd.DataFrame:
    df = pd.read_csv(csv_path)
    df["has_verified_auction_price"] = (
        df["has_verified_auction_price"].astype(str).str.lower().isin(["true", "1", "yes"])
    )
    ratings = df.apply(compute_transparent_ratings_row, axis=1, result_type="expand")
    df["raid_rating"] = ratings["raid_rating"]
    df["defense_rating"] = ratings["defense_rating"]
    df["overall_rating"] = ratings["overall_rating"]

    df["pos_raider"] = (df["position"].str.upper() == "RAIDER").astype(float)
    df["pos_defender"] = (df["position"].str.upper() == "DEFENDER").astype(float)
    df["pos_all_rounder"] = (df["position"].str.upper() == "ALL_ROUNDER").astype(float)
    return df


def build_feature_dict(payload: dict) -> dict:
    pos = str(payload.get("position", "RAIDER")).upper()
    overall = payload.get("overall_rating")
    if overall is None:
        overall = compute_transparent_ratings_row(pd.Series(payload))["overall_rating"]

    return {
        "age": float(payload.get("age", 25)),
        "pos_raider": 1.0 if pos == "RAIDER" else 0.0,
        "pos_defender": 1.0 if pos == "DEFENDER" else 0.0,
        "pos_all_rounder": 1.0 if pos == "ALL_ROUNDER" else 0.0,
        "matches_played": float(payload.get("matches_played", 0)),
        "total_raid_points": float(payload.get("total_raid_points", 0)),
        "total_tackle_points": float(payload.get("total_tackle_points", 0)),
        "raid_success_rate": float(payload.get("raid_success_rate", 0)),
        "tackle_success_rate": float(payload.get("tackle_success_rate", 0)),
        "average_raid_points": float(payload.get("average_raid_points", 0)),
        "average_tackle_points": float(payload.get("average_tackle_points", 0)),
        "super_raids": float(payload.get("super_raids", 0)),
        "super_tackles": float(payload.get("super_tackles", 0)),
        "consistency_rating": float(payload.get("consistency_rating", 70)),
        "overall_rating": float(overall),
        "base_price_lakhs": float(payload.get("base_price_lakhs", 20)),
    }


def categorize_performance(score: float) -> str:
    if score >= 90:
        return "Elite"
    if score >= 80:
        return "Excellent"
    if score >= 70:
        return "Good"
    if score >= 60:
        return "Average"
    return "Developing"

