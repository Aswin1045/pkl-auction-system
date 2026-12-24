"""Match verified PKL player image URLs to database players strictly by normalized name.

Never scrapes unauthorized websites or assigns random photos.
Input JSON/CSV format:
  player_name, team (optional), image_url, source_note, profile_source_url
"""
import argparse
import csv
import json
from pathlib import Path
import urllib.request


def load_mappings(path: Path) -> list[dict]:
    if path.suffix.lower() == ".json":
        raw = json.loads(path.read_text(encoding="utf-8"))
        return [
            {
                "playerName": r.get("playerName") or r.get("player_name", ""),
                "team": r.get("team", ""),
                "imageUrl": r.get("imageUrl") or r.get("image_url", ""),
                "sourceNote": r.get("sourceNote") or r.get("source_note", ""),
                "profileSourceUrl": r.get("profileSourceUrl") or r.get("profile_source_url", ""),
            }
            for r in raw
        ]
    out = []
    with path.open(encoding="utf-8") as f:
        for row in csv.DictReader(f):
            out.append({
                "playerName": row.get("player_name") or row.get("playerName", ""),
                "team": row.get("team", ""),
                "imageUrl": row.get("image_url") or row.get("imageUrl", ""),
                "sourceNote": row.get("source_note") or row.get("sourceNote", ""),
                "profileSourceUrl": row.get("profile_source_url") or row.get("profileSourceUrl", ""),
            })
    return out


def push_to_api(api_base: str, token: str, mappings: list[dict]) -> dict:
    req = urllib.request.Request(
        f"{api_base.rstrip('/')}/api/admin/import/images",
        data=json.dumps(mappings).encode("utf-8"),
        headers={"Content-Type": "application/json", "Authorization": f"Bearer {token}"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=30) as resp:
        return json.loads(resp.read().decode("utf-8"))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Apply verified PKL player image URL mappings.")
    parser.add_argument("--input", required=True, type=Path, help="CSV or JSON mapping file")
    parser.add_argument("--api", default="http://127.0.0.1:8081", help="Backend origin")
    parser.add_argument("--token", required=True, help="Admin JWT token")
    args = parser.parse_args()

    items = load_mappings(args.input)
    result = push_to_api(args.api, args.token, items)
    print(json.dumps(result, indent=2))

