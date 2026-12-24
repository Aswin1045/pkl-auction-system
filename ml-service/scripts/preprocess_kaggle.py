"""Preprocess raw Kaggle Pro Kabaddi player CSV files into standardized platform format."""
import argparse
from pathlib import Path
import pandas as pd


COLUMN_ALIASES = {
    "player_name": ["player_name", "name", "player", "full_name"],
    "age": ["age"],
    "nationality": ["nationality", "country"],
    "position": ["position", "role", "category"],
    "previous_team": ["previous_team", "team", "franchise"],
    "matches_played": ["matches_played", "matches", "mp", "mat"],
    "total_raid_points": ["total_raid_points", "raid_points", "raid_pts"],
    "total_tackle_points": ["total_tackle_points", "tackle_points", "tackle_pts"],
    "successful_raids": ["successful_raids", "succ_raids"],
    "unsuccessful_raids": ["unsuccessful_raids", "unsucc_raids"],
    "successful_tackles": ["successful_tackles", "succ_tackles"],
    "super_raids": ["super_raids"],
    "super_tackles": ["super_tackles"],
    "base_price_lakhs": ["base_price_lakhs", "base_price"],
    "historical_auction_price_lakhs": ["historical_auction_price_lakhs", "sold_price", "auction_price"],
}


def find_col(df: pd.DataFrame, aliases: list[str]) -> str | None:
    lower_map = {c.strip().lower(): c for c in df.columns}
    for alias in aliases:
        if alias in lower_map:
            return lower_map[alias]
    return None


def standardize_position(raw: str) -> str:
    val = str(raw).strip().upper()
    if "ALL" in val:
        return "ALL_ROUNDER"
    if "DEF" in val:
        return "DEFENDER"
    return "RAIDER"


def preprocess(input_csv: Path, output_csv: Path, data_source: str = "KAGGLE_IMPORT") -> None:
    raw = pd.read_csv(input_csv)
    out = pd.DataFrame()

    for target, aliases in COLUMN_ALIASES.items():
        src = find_col(raw, aliases)
        if src is not None:
            out[target] = raw[src]
        elif target == "nationality":
            out[target] = "India"
        elif target == "age":
            out[target] = 25
        elif target == "position":
            out[target] = "RAIDER"
        elif target == "previous_team":
            out[target] = "Unknown"
        elif target == "base_price_lakhs":
            out[target] = 20.0
        elif target == "historical_auction_price_lakhs":
            out[target] = pd.NA
        else:
            out[target] = 0

    out["player_name"] = out["player_name"].astype(str).str.strip()
    out = out[out["player_name"].str.len() > 0].drop_duplicates(subset=["player_name"])
    out["position"] = out["position"].apply(standardize_position)

    numeric_cols = [
        "age", "matches_played", "total_raid_points", "total_tackle_points",
        "successful_raids", "unsuccessful_raids", "successful_tackles",
        "super_raids", "super_tackles", "base_price_lakhs",
    ]
    for col in numeric_cols:
        out[col] = pd.to_numeric(out[col], errors="coerce").fillna(0)

    out["average_raid_points"] = (
        out["total_raid_points"] / out["matches_played"].clip(lower=1)
    ).round(2)
    out["average_tackle_points"] = (
        out["total_tackle_points"] / out["matches_played"].clip(lower=1)
    ).round(2)

    total_raids = (out["successful_raids"] + out["unsuccessful_raids"]).clip(lower=1)
    out["raid_success_rate"] = ((out["successful_raids"] / total_raids) * 100).clip(0, 100).round(1)
    out["tackle_success_rate"] = (
        (out["successful_tackles"] / out["matches_played"].clip(lower=1) / 4.5) * 100
    ).clip(0, 100).round(1)
    out["consistency_rating"] = 75.0
    out["season"] = "Kaggle Historical"
    out["has_verified_auction_price"] = out["historical_auction_price_lakhs"].notna()
    out["profile_image_url"] = ""
    out["image_source_note"] = "Assign verified free-license portrait URL via Admin UI"
    out["data_source"] = data_source

    output_csv.parent.mkdir(parents=True, exist_ok=True)
    out.to_csv(output_csv, index=False)
    print(f"Wrote {len(out)} cleaned player rows to {output_csv}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Clean raw Kaggle PKL player CSV.")
    parser.add_argument("--input", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--source", default="KAGGLE_IMPORT")
    args = parser.parse_args()
    preprocess(args.input, args.output, args.source)

