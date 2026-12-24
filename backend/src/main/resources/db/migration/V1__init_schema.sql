-- PKL AI Auction — PostgreSQL 16 Schema (V1)
-- Covers all 14 core entities + rating_configs with proper constraints and indexes.

CREATE TABLE IF NOT EXISTS roles (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(40) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS teams (
    id BIGSERIAL PRIMARY KEY,
    team_name VARCHAR(100) NOT NULL UNIQUE,
    short_code VARCHAR(10) NOT NULL UNIQUE,
    owner_name VARCHAR(120) NOT NULL,
    city VARCHAR(80),
    primary_color VARCHAR(20) NOT NULL DEFAULT '#1E3A8A',
    accent_color VARCHAR(20) NOT NULL DEFAULT '#F97316',
    logo_url VARCHAR(500),
    initial_purse NUMERIC(12, 2) NOT NULL DEFAULT 500.00,
    remaining_purse NUMERIC(12, 2) NOT NULL DEFAULT 500.00,
    total_spending NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    target_raiders INT NOT NULL DEFAULT 6,
    target_defenders INT NOT NULL DEFAULT 7,
    target_all_rounders INT NOT NULL DEFAULT 3,
    max_squad_size INT NOT NULL DEFAULT 18,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_team_purse CHECK (remaining_purse >= 0)
);

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE IF NOT EXISTS players (
    id BIGSERIAL PRIMARY KEY,
    player_key VARCHAR(100) UNIQUE,
    player_name VARCHAR(140) NOT NULL,
    profile_image_url VARCHAR(600),
    image_source_note VARCHAR(300),
    age INT NOT NULL CHECK (age BETWEEN 16 AND 45),
    nationality VARCHAR(60) NOT NULL,
    position VARCHAR(30) NOT NULL CHECK (position IN ('RAIDER', 'DEFENDER', 'ALL_ROUNDER')),
    category VARCHAR(10) NOT NULL DEFAULT 'B',
    previous_team VARCHAR(100),
    base_price NUMERIC(12, 2) NOT NULL DEFAULT 20.00 CHECK (base_price > 0),
    historical_auction_price NUMERIC(12, 2),
    has_verified_auction_price BOOLEAN NOT NULL DEFAULT FALSE,
    data_source VARCHAR(40) NOT NULL DEFAULT 'DEMONSTRATION_DATA',
    notes VARCHAR(600),
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'IN_AUCTION', 'SOLD', 'UNSOLD')),
    strengths VARCHAR(500),
    weaknesses VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_players_position ON players(position);
CREATE INDEX IF NOT EXISTS idx_players_status ON players(status);

CREATE TABLE IF NOT EXISTS player_statistics (
    id BIGSERIAL PRIMARY KEY,
    player_id BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    season VARCHAR(40) NOT NULL DEFAULT 'Season 11',
    matches_played INT NOT NULL DEFAULT 0,
    total_raid_points INT NOT NULL DEFAULT 0,
    total_tackle_points INT NOT NULL DEFAULT 0,
    successful_raids INT NOT NULL DEFAULT 0,
    unsuccessful_raids INT NOT NULL DEFAULT 0,
    successful_tackles INT NOT NULL DEFAULT 0,
    super_raids INT NOT NULL DEFAULT 0,
    super_tackles INT NOT NULL DEFAULT 0,
    raid_success_rate NUMERIC(6, 2) NOT NULL DEFAULT 0.00,
    tackle_success_rate NUMERIC(6, 2) NOT NULL DEFAULT 0.00,
    average_raid_points NUMERIC(6, 2) NOT NULL DEFAULT 0.00,
    average_tackle_points NUMERIC(6, 2) NOT NULL DEFAULT 0.00,
    consistency_input NUMERIC(6, 2) NOT NULL DEFAULT 75.00,
    data_source VARCHAR(40) NOT NULL DEFAULT 'DEMONSTRATION_DATA',
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_player_stats_player ON player_statistics(player_id);

CREATE TABLE IF NOT EXISTS rating_configs (
    id BIGSERIAL PRIMARY KEY,
    config_name VARCHAR(60) NOT NULL UNIQUE,
    raider_raid_sr_weight NUMERIC(5, 2) NOT NULL DEFAULT 30.00,
    raider_avg_raid_weight NUMERIC(5, 2) NOT NULL DEFAULT 25.00,
    raider_total_raid_weight NUMERIC(5, 2) NOT NULL DEFAULT 20.00,
    raider_consistency_weight NUMERIC(5, 2) NOT NULL DEFAULT 15.00,
    raider_matches_weight NUMERIC(5, 2) NOT NULL DEFAULT 10.00,
    defender_tackle_sr_weight NUMERIC(5, 2) NOT NULL DEFAULT 30.00,
    defender_avg_tackle_weight NUMERIC(5, 2) NOT NULL DEFAULT 25.00,
    defender_total_tackle_weight NUMERIC(5, 2) NOT NULL DEFAULT 20.00,
    defender_consistency_weight NUMERIC(5, 2) NOT NULL DEFAULT 15.00,
    defender_matches_weight NUMERIC(5, 2) NOT NULL DEFAULT 10.00,
    allrounder_raid_weight NUMERIC(5, 2) NOT NULL DEFAULT 40.00,
    allrounder_defense_weight NUMERIC(5, 2) NOT NULL DEFAULT 40.00,
    allrounder_consistency_weight NUMERIC(5, 2) NOT NULL DEFAULT 10.00,
    allrounder_matches_weight NUMERIC(5, 2) NOT NULL DEFAULT 10.00,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS player_ratings (
    id BIGSERIAL PRIMARY KEY,
    player_id BIGINT NOT NULL UNIQUE REFERENCES players(id) ON DELETE CASCADE,
    overall_rating NUMERIC(6, 2) NOT NULL,
    raid_rating NUMERIC(6, 2) NOT NULL,
    defense_rating NUMERIC(6, 2) NOT NULL,
    consistency_rating NUMERIC(6, 2) NOT NULL,
    match_participation_score NUMERIC(6, 2) NOT NULL,
    rating_category VARCHAR(30) NOT NULL,
    fitness_indicator VARCHAR(60) NOT NULL DEFAULT 'Data-dependent',
    calculation_breakdown TEXT,
    data_source VARCHAR(40) NOT NULL DEFAULT 'STATISTICALLY_CALCULATED',
    calculated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS player_predictions (
    id BIGSERIAL PRIMARY KEY,
    player_id BIGINT NOT NULL UNIQUE REFERENCES players(id) ON DELETE CASCADE,
    predicted_price NUMERIC(12, 2) NOT NULL,
    price_range_low NUMERIC(12, 2) NOT NULL,
    price_range_high NUMERIC(12, 2) NOT NULL,
    uncertainty_std NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    best_model VARCHAR(60),
    prediction_mode VARCHAR(40) NOT NULL DEFAULT 'ESTIMATED_VALUATION',
    model_breakdown_json TEXT,
    feature_importance_json TEXT,
    expected_raid_points_season NUMERIC(8, 2) NOT NULL DEFAULT 0.00,
    expected_tackle_points_season NUMERIC(8, 2) NOT NULL DEFAULT 0.00,
    expected_overall_score NUMERIC(6, 2) NOT NULL DEFAULT 0.00,
    performance_category VARCHAR(30),
    data_honesty_notice TEXT,
    provenance_label VARCHAR(40) NOT NULL DEFAULT 'AI_PREDICTED',
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS auctions (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(160) NOT NULL,
    season VARCHAR(40) NOT NULL DEFAULT 'Season 12 Demo',
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'LIVE', 'PAUSED', 'COMPLETED')),
    bid_increment NUMERIC(12, 2) NOT NULL DEFAULT 5.00 CHECK (bid_increment > 0),
    timer_seconds INT NOT NULL DEFAULT 45,
    ai_draft_mode_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    current_auction_player_id BIGINT,
    started_at TIMESTAMP WITH TIME ZONE,
    ended_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS auction_players (
    id BIGSERIAL PRIMARY KEY,
    auction_id BIGINT NOT NULL REFERENCES auctions(id) ON DELETE CASCADE,
    player_id BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    lot_order INT NOT NULL,
    base_price NUMERIC(12, 2) NOT NULL,
    current_bid NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    highest_team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'LIVE', 'SOLD', 'UNSOLD')),
    lot_ends_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_auction_player UNIQUE (auction_id, player_id)
);
CREATE INDEX IF NOT EXISTS idx_auction_players_auction ON auction_players(auction_id, status);

CREATE TABLE IF NOT EXISTS bids (
    id BIGSERIAL PRIMARY KEY,
    auction_id BIGINT NOT NULL REFERENCES auctions(id) ON DELETE CASCADE,
    auction_player_id BIGINT NOT NULL REFERENCES auction_players(id) ON DELETE CASCADE,
    player_id BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    placed_by_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    valid BOOLEAN NOT NULL DEFAULT TRUE,
    placed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_bids_auction_player ON bids(auction_player_id, placed_at DESC);

CREATE TABLE IF NOT EXISTS team_squads (
    id BIGSERIAL PRIMARY KEY,
    team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    player_id BIGINT NOT NULL UNIQUE REFERENCES players(id) ON DELETE CASCADE,
    auction_id BIGINT REFERENCES auctions(id) ON DELETE SET NULL,
    purchase_price NUMERIC(12, 2) NOT NULL,
    acquisition_mode VARCHAR(30) NOT NULL DEFAULT 'REAL_AUCTION' CHECK (acquisition_mode IN ('REAL_AUCTION', 'AI_DRAFT', 'RETENTION')),
    acquired_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS auction_results (
    id BIGSERIAL PRIMARY KEY,
    auction_id BIGINT NOT NULL REFERENCES auctions(id) ON DELETE CASCADE,
    auction_player_id BIGINT NOT NULL UNIQUE REFERENCES auction_players(id) ON DELETE CASCADE,
    player_id BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    winning_team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    final_price NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    outcome VARCHAR(20) NOT NULL CHECK (outcome IN ('SOLD', 'UNSOLD')),
    decision_mode VARCHAR(30) NOT NULL DEFAULT 'REAL_AUCTION' CHECK (decision_mode IN ('REAL_AUCTION', 'AI_DRAFT')),
    notes VARCHAR(500),
    decided_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS team_recommendations (
    id BIGSERIAL PRIMARY KEY,
    player_id BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    suitability_score NUMERIC(6, 2) NOT NULL,
    budget_fit VARCHAR(30) NOT NULL,
    position_need VARCHAR(30) NOT NULL,
    squad_balance_fit VARCHAR(30) NOT NULL,
    explanation VARCHAR(600) NOT NULL,
    provenance_label VARCHAR(40) NOT NULL DEFAULT 'AI_RECOMMENDATION',
    computed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_team_rec_player ON team_recommendations(player_id, suitability_score DESC);

CREATE TABLE IF NOT EXISTS notifications (
    id BIGSERIAL PRIMARY KEY,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(140) NOT NULL,
    message VARCHAR(600) NOT NULL,
    read_flag BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

