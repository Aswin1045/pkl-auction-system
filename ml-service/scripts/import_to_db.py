"""Import standardized PKL player CSV into PostgreSQL."""
import argparse
import os
from pathlib import Path
import pandas as pd


def import_csv(csv_path: Path, db_url: str) -> None:
    try:
        import psycopg2
    except ImportError as exc:
        raise SystemExit("Install psycopg2-binary to run PostgreSQL import.") from exc

    df = pd.read_csv(csv_path)
    conn = psycopg2.connect(db_url)
    cur = conn.cursor()
    inserted = 0

    try:
        for _, row in df.iterrows():
            player_name = str(row["player_name"]).strip()
            cur.execute("SELECT id FROM players WHERE lower(player_name) = lower(%s)", (player_name,))
            existing = cur.fetchone()
            if existing:
                continue

            img = str(row.get("profile_image_url", "") or "").strip() or None
            cur.execute(
                """
                INSERT INTO players (
                    player_name, profile_image_url, image_source_note, age, nationality,
                    position, category, previous_team, base_price, data_source, status
                ) VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, 'AVAILABLE')
                RETURNING id
                """,
                (
                    player_name,
                    img,
                    str(row.get("image_source_note", "") or "") or None,
                    int(row.get("age", 25)),
                    str(row.get("nationality", "India")),
                    str(row.get("position", "RAIDER")).upper(),
                    str(row.get("category", "B")),
                    str(row.get("previous_team", "Free Agent")),
                    float(row.get("base_price_lakhs", 20.0)),
                    str(row.get("data_source", "KAGGLE_IMPORT")),
                ),
            )
            player_id = cur.fetchone()[0]

            cur.execute(
                """
                INSERT INTO player_statistics (
                    player_id, season, matches_played, total_raid_points, total_tackle_points,
                    successful_raids, unsuccessful_raids, successful_tackles, super_raids,
                    super_tackles, raid_success_rate, tackle_success_rate,
                    average_raid_points, average_tackle_points, data_source
                ) VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
                """,
                (
                    player_id,
                    str(row.get("season", "Season 11")),
                    int(row.get("matches_played", 0)),
                    int(row.get("total_raid_points", 0)),
                    int(row.get("total_tackle_points", 0)),
                    int(row.get("successful_raids", 0)),
                    int(row.get("unsuccessful_raids", 0)),
                    int(row.get("successful_tackles", 0)),
                    int(row.get("super_raids", 0)),
                    int(row.get("super_tackles", 0)),
                    float(row.get("raid_success_rate", 0)),
                    float(row.get("tackle_success_rate", 0)),
                    float(row.get("average_raid_points", 0)),
                    float(row.get("average_tackle_points", 0)),
                    str(row.get("data_source", "KAGGLE_IMPORT")),
                ),
            )
            inserted += 1

        conn.commit()
        print(f"Imported {inserted} new players into PostgreSQL.")
    except Exception:
        conn.rollback()
        raise
    finally:
        cur.close()
        conn.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Import standardized PKL CSV to PostgreSQL.")
    parser.add_argument("--csv", required=True, type=Path)
    parser.add_argument("--db-url", default=os.getenv("DATABASE_URL"))
    args = parser.parse_args()
    if not args.db_url:
        raise SystemExit("Provide --db-url or set DATABASE_URL.")
    import_csv(args.csv, args.db_url)

