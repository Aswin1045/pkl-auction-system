-- PKL AI Auction — Uniform Squad Rules for All 12 Franchises (V5)
-- Rules: min 18 / max 25 total players, min 2 / max 4 foreign players.

ALTER TABLE teams ADD COLUMN IF NOT EXISTS min_squad_size INT NOT NULL DEFAULT 18;
ALTER TABLE teams ADD COLUMN IF NOT EXISTS min_foreign_players INT NOT NULL DEFAULT 2;
ALTER TABLE teams ADD COLUMN IF NOT EXISTS max_foreign_players INT NOT NULL DEFAULT 4;
UPDATE teams SET max_squad_size = 25 WHERE max_squad_size < 25;

ALTER TABLE game_rooms ADD COLUMN IF NOT EXISTS min_squad_size INT NOT NULL DEFAULT 18;
ALTER TABLE game_rooms ADD COLUMN IF NOT EXISTS min_foreign_players INT NOT NULL DEFAULT 2;
ALTER TABLE game_rooms ADD COLUMN IF NOT EXISTS max_foreign_players INT NOT NULL DEFAULT 4;

ALTER TABLE room_team_states ADD COLUMN IF NOT EXISTS foreign_players_count INT NOT NULL DEFAULT 0;
ALTER TABLE room_team_states ADD COLUMN IF NOT EXISTS indian_players_count INT NOT NULL DEFAULT 0;

