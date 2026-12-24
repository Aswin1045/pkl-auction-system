# Dataset Sources, Verification & Provenance Guide

This document catalogs real, publicly verifiable Pro Kabaddi League (PKL) data sources, licenses, and how this platform handles player photos and data provenance without fabricating records.

## 1. Kaggle Datasets (Historical Stats & Auctions)

Search these verified titles directly on [Kaggle](https://www.kaggle.com) (exact download URLs depend on Kaggle authentication and dataset version; users can run the preprocessing script after downloading CSVs locally):

| Dataset Title (Kaggle) | Contents | Typical Usage | Notes |
|---|---|---|---|
| `Pro Kabaddi League - Players Stats` (Seasons 1–7) | Raider & defender stats, raid points, tackle points, matches played | Historical multi-season statistics & baseline training features | Verify individual uploader license on Kaggle before redistribution |
| `Pro Kabaddi League Dataset` (match & player tables, e.g., `DS_match.csv`) | Match-level records, venues, results, team performance | Historical match analytics & consistency calculations | Often licensed CC0 or CC BY-SA; confirm on dataset page |
| `Pro Kabaddi All Seasons Match Data` (2014–2024) | Multi-season match and aggregated player records | Extended career totals & season-over-season trends | Good source for recent PKL seasons |
| `Pro Kabbadi League 2023 auction dataset` | Player category, base price, sold price, franchise | Supervised auction price modeling | Real PKL Season 10 auction price labels |

### Preprocessing & Import Pipeline

Use the scripts in `ml-service/scripts/`:

```bash
# 1. Clean raw Kaggle CSV(s) into the standardized platform schema
python ml-service/scripts/preprocess_kaggle.py \
  --input path/to/raw_kaggle_players.csv \
  --output ml-service/data/processed/players_standardized.csv

# 2. Import standardized CSV directly into PostgreSQL
python ml-service/scripts/import_to_db.py \
  --csv ml-service/data/processed/players_standardized.csv \
  --db-url "$DATABASE_URL"
```

## 2. Built-in Curated Dataset (`ml-service/data/pkl_players_curated.csv`)

To make the application immediately functional out of the box without requiring manual Kaggle downloads first, the repository ships with a carefully labeled curated dataset of 24 well-known PKL players across all 12 franchises and all 3 positions (Raider, Defender, All-Rounder).

### Field-Level Provenance Honesty

- **Verified Public Figures (`OFFICIALLY_SOURCED` / public reporting)**:
  - Career headline totals where publicly reported (e.g., Pardeep Narwal ~1,801 raid pts / 190 matches, Arjun Deshwal 1,383 raid pts / 132 matches, Pawan Sehrawat 1,340 raid pts / 142 matches, Naveen Kumar ~1,120 raid pts / 111 matches, Fazel Atrachali 597 tackle pts / 207 matches, Mohammadreza Shadloui 391 tackle pts / 109 matches).
  - PKL Season 11 (2024) public auction sale prices for the top crorepati signings (e.g., Sachin Tanwar ₹2.15 Cr, Mohammadreza Shadloui ₹2.07 Cr, Guman Singh ₹1.97 Cr, Pawan Sehrawat ₹1.725 Cr, Bharat Hooda ₹1.30 Cr, Maninder Singh ₹1.15 Cr, Ajinkya Pawar ₹1.1075 Cr, Sunil Kumar ₹1.015 Cr, Pardeep Narwal ₹70L, Krishan Dhull ₹70L, Manjeet Dahiya ₹80L).
- **Estimated / Derived Splits (`DEMONSTRATION_DATA`)**:
  - Granular per-season fields not publicly verified for every player in one open CSV (e.g., exact unsuccessful raid counts, consistency indices, super raid/tackle splits for supporting squad players, and base price tiers) are explicitly tagged `DEMONSTRATION_DATA` in the database `data_source` column and displayed with a clear transparency badge in the UI.
  - Admins can edit any player's stats or upload verified Kaggle CSV exports at any time and trigger `/api/ratings/recalculate` to recompute ratings immediately.

## 3. Player Photographs Policy

We enforce a strict **no random photo assignment** and **respectful licensing** policy:

- Player photo URLs are stored in `players.profile_image_url` alongside `players.image_source_note`.
- Verified Wikimedia Commons files available under Creative Commons / public license include:
  - **Pawan Sehrawat**: `Pawan Sherawat with Arjuna Award (cropped).jpg` on Wikimedia Commons (resolved via Wikimedia Commons URL in the seed file; falls back cleanly if network/rate limits block hotlinking).
  - **Fazel Atrachali**: Featured in Wikimedia Commons Iran national kabaddi team imagery (individual portrait URL left empty unless explicitly verified by admin so no wrong/cropped group face is assigned).
- For players without an individually verified freely licensed photograph, `profile_image_url` is set to `null` (never mismatched or randomly assigned). The frontend renders a high-contrast, jersey-styled broadcast fallback avatar displaying the player's verified initials, position accent color, and overall rating ring.
- Admins can upload or set verified `profile_image_url` values directly from the **Admin Dashboard → Player Management** screen, with optional source/license notes.

## 4. Machine Learning Evaluation Honesty

- `ml-service` trains **three regression models** (Linear Regression, Random Forest Regressor, XGBoost Regressor) on the curated dataset using real historical Season 11 auction sale prices where available (flagged in `has_verified_auction_price = true`) and clearly reports:
  - **Cross-validation / holdout sample size (`n_samples`)**
  - **MAE, RMSE, and R²** in INR Lakhs
  - **Data honesty warning** whenever the training set is small (< 100 verified auction rows) or contains estimated demonstration labels, so users never mistake small-sample metrics for production-grade forecasting.
- If a player lacks historical auction labels in a custom import, the valuation endpoint falls back transparently to a formula-based **Estimated Valuation Model** and sets `prediction_mode = "ESTIMATED_VALUATION"` instead of claiming supervised model accuracy.

