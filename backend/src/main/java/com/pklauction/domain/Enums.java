package com.pklauction.domain;

public final class Enums {
    private Enums() {}

    public enum Position {
        RAIDER, DEFENDER, ALL_ROUNDER
    }

    public enum PlayerStatus {
        AVAILABLE, IN_AUCTION, SOLD, UNSOLD
    }

    public enum AuctionStatus {
        DRAFT, LIVE, PAUSED, COMPLETED
    }

    public enum LotStatus {
        QUEUED, LIVE, SOLD, UNSOLD
    }

    public enum AuctionOutcome {
        SOLD, UNSOLD
    }

    public enum DecisionMode {
        REAL_AUCTION, AI_DRAFT, RETENTION
    }

    public enum DataSource {
        OFFICIALLY_SOURCED, STATISTICALLY_CALCULATED, AI_PREDICTED, DEMONSTRATION_DATA, KAGGLE_IMPORT
    }
}

