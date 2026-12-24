from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)


def test_health_endpoint():
    res = client.get("/health")
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "UP"
    assert body["verified_samples"] >= 10


def test_model_info_endpoint():
    res = client.get("/model-info")
    assert res.status_code == 200
    body = res.json()
    model_names = {m["model_name"] for m in body["price_models"]}
    assert {"LinearRegression", "RandomForestRegressor", "XGBoostRegressor"} <= model_names
    assert len(body["feature_importance"]) > 0


def test_predict_price_and_performance():
    payload = {
        "player_id": 1,
        "player_name": "Test Raider",
        "age": 25,
        "position": "RAIDER",
        "matches_played": 120,
        "total_raid_points": 1100,
        "total_tackle_points": 20,
        "successful_raids": 880,
        "unsuccessful_raids": 340,
        "successful_tackles": 16,
        "super_raids": 30,
        "super_tackles": 1,
        "raid_success_rate": 72.1,
        "tackle_success_rate": 38.0,
        "average_raid_points": 9.17,
        "average_tackle_points": 0.17,
        "consistency_rating": 88.0,
        "base_price_lakhs": 30.0,
    }
    price_res = client.post("/predict/price", json=payload)
    assert price_res.status_code == 200
    p_body = price_res.json()
    assert p_body["predicted_price_lakhs"] >= 30.0
    assert p_body["price_range_low_lakhs"] <= p_body["predicted_price_lakhs"] <= p_body["price_range_high_lakhs"]
    assert p_body["provenance_label"] == "AI_PREDICTED"

    perf_res = client.post("/predict/performance", json=payload)
    assert perf_res.status_code == 200
    f_body = perf_res.json()
    assert f_body["expected_raid_points_per_season"] > 100
    assert f_body["performance_category"] in {"Elite", "Excellent", "Good", "Average", "Developing"}


def test_recommend_players():
    req = {
        "team": {
            "team_id": 1,
            "team_name": "Tamil Thalaivas",
            "remaining_purse_lakhs": 300.0,
            "squad_size": 4,
            "raider_count": 1,
            "defender_count": 3,
            "all_rounder_count": 0,
            "target_raiders": 6,
            "target_defenders": 7,
            "target_all_rounders": 3,
        },
        "candidates": [
            {
                "player_id": 10,
                "player_name": "Elite Raider",
                "age": 24,
                "position": "RAIDER",
                "matches_played": 100,
                "total_raid_points": 950,
                "total_tackle_points": 15,
                "raid_success_rate": 71.0,
                "tackle_success_rate": 32.0,
                "average_raid_points": 9.5,
                "average_tackle_points": 0.15,
                "consistency_rating": 89.0,
                "base_price_lakhs": 30.0,
            },
            {
                "player_id": 11,
                "player_name": "Spare Defender",
                "age": 29,
                "position": "DEFENDER",
                "matches_played": 60,
                "total_raid_points": 5,
                "total_tackle_points": 120,
                "raid_success_rate": 25.0,
                "tackle_success_rate": 52.0,
                "average_raid_points": 0.08,
                "average_tackle_points": 2.0,
                "consistency_rating": 72.0,
                "base_price_lakhs": 20.0,
            },
        ],
    }
    res = client.post("/recommend/players", json=req)
    assert res.status_code == 200
    recs = res.json()["recommendations"]
    assert len(recs) == 2
    assert recs[0]["player_name"] == "Elite Raider"
    assert recs[0]["recommendation_score"] > recs[1]["recommendation_score"]

