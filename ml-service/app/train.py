"""CLI entry point to train and persist PKL ML models."""
import json
from app.models import train_and_persist_models


if __name__ == "__main__":
    meta = train_and_persist_models()
    print(json.dumps(meta, indent=2))

