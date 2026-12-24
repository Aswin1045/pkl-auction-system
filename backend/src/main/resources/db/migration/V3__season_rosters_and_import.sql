-- PKL AI Auction — Season Management & Complete Roster Upgrade (V3)

ALTER TABLE players ADD COLUMN IF NOT EXISTS normalized_name VARCHAR(160);
ALTER TABLE players ADD COLUMN IF NOT EXISTS profile_source_url VARCHAR(600);
ALTER TABLE players ADD COLUMN IF NOT EXISTS active_season VARCHAR(40) DEFAULT 'Season 11';
ALTER TABLE players ADD COLUMN IF NOT EXISTS roster_status VARCHAR(30) DEFAULT 'ACTIVE_SQUAD';
ALTER TABLE players ADD COLUMN IF NOT EXISTS stats_verified BOOLEAN DEFAULT FALSE;
ALTER TABLE players ALTER COLUMN age DROP NOT NULL;

CREATE INDEX IF NOT EXISTS idx_players_normalized_name ON players(normalized_name);
CREATE INDEX IF NOT EXISTS idx_players_active_season ON players(active_season);
CREATE INDEX IF NOT EXISTS idx_players_roster_status ON players(roster_status);

CREATE TABLE IF NOT EXISTS player_seasons (
    id BIGSERIAL PRIMARY KEY,
    player_id BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    season VARCHAR(40) NOT NULL,
    team_name VARCHAR(100) NOT NULL,
    roster_category VARCHAR(30) NOT NULL DEFAULT 'ACTIVE_SQUAD'
        CHECK (roster_category IN ('ACTIVE_SQUAD', 'HISTORICAL')),
    position VARCHAR(30) NOT NULL CHECK (position IN ('RAIDER', 'DEFENDER', 'ALL_ROUNDER')),
    base_price NUMERIC(12, 2),
    sold_price NUMERIC(12, 2),
    source_url VARCHAR(600),
    data_source VARCHAR(40) NOT NULL DEFAULT 'OFFICIALLY_SOURCED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_player_season_team UNIQUE (player_id, season, team_name)
);
CREATE INDEX IF NOT EXISTS idx_player_seasons_season ON player_seasons(season);
CREATE INDEX IF NOT EXISTS idx_player_seasons_team ON player_seasons(team_name);
CREATE INDEX IF NOT EXISTS idx_player_seasons_player ON player_seasons(player_id);

