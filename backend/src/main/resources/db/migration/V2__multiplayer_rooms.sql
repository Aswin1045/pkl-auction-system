-- PKL AI Auction — Multiplayer Friends Auction Schema (V2)

CREATE TABLE IF NOT EXISTS game_rooms (
    id BIGSERIAL PRIMARY KEY,
    room_code VARCHAR(10) NOT NULL UNIQUE,
    room_name VARCHAR(120) NOT NULL,
    game_mode VARCHAR(30) NOT NULL CHECK (game_mode IN ('SINGLE_PLAYER', 'PRIVATE_MULTIPLAYER', 'PUBLIC_MULTIPLAYER')),
    privacy VARCHAR(20) NOT NULL CHECK (privacy IN ('PRIVATE', 'PUBLIC')),
    status VARCHAR(20) NOT NULL DEFAULT 'LOBBY' CHECK (status IN ('LOBBY', 'LIVE', 'PAUSED', 'COMPLETED')),
    host_user_id BIGINT NOT NULL REFERENCES users(id),
    auction_id BIGINT NOT NULL REFERENCES auctions(id) ON DELETE CASCADE,
    max_participants INT NOT NULL DEFAULT 6 CHECK (max_participants BETWEEN 1 AND 12),
    num_teams INT NOT NULL DEFAULT 6 CHECK (num_teams BETWEEN 2 AND 12),
    initial_purse NUMERIC(12, 2) NOT NULL DEFAULT 500.00 CHECK (initial_purse > 0),
    auction_type VARCHAR(30) NOT NULL DEFAULT 'STANDARD',
    min_bid_increment NUMERIC(12, 2) NOT NULL DEFAULT 5.00 CHECK (min_bid_increment > 0),
    timer_seconds INT NOT NULL DEFAULT 45 CHECK (timer_seconds BETWEEN 10 AND 180),
    max_squad_size INT NOT NULL DEFAULT 15 CHECK (max_squad_size BETWEEN 3 AND 25),
    player_pool_type VARCHAR(30) NOT NULL DEFAULT 'ALL',
    shared_team_mode BOOLEAN NOT NULL DEFAULT FALSE,
    auto_progress BOOLEAN NOT NULL DEFAULT FALSE,
    chat_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_game_rooms_privacy_status ON game_rooms(privacy, status);

CREATE TABLE IF NOT EXISTS room_participants (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES game_rooms(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id),
    display_name VARCHAR(120) NOT NULL,
    team_id BIGINT REFERENCES teams(id) ON DELETE SET NULL,
    ready BOOLEAN NOT NULL DEFAULT FALSE,
    connected BOOLEAN NOT NULL DEFAULT TRUE,
    is_host BOOLEAN NOT NULL DEFAULT FALSE,
    removed BOOLEAN NOT NULL DEFAULT FALSE,
    joined_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    last_seen_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_room_participant UNIQUE (room_id, user_id)
);
CREATE INDEX IF NOT EXISTS idx_room_participants_room ON room_participants(room_id);

CREATE TABLE IF NOT EXISTS room_team_states (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES game_rooms(id) ON DELETE CASCADE,
    team_id BIGINT NOT NULL REFERENCES teams(id),
    initial_purse NUMERIC(12, 2) NOT NULL,
    remaining_purse NUMERIC(12, 2) NOT NULL CHECK (remaining_purse >= 0),
    total_spending NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    squad_size INT NOT NULL DEFAULT 0,
    raiders_count INT NOT NULL DEFAULT 0,
    defenders_count INT NOT NULL DEFAULT 0,
    all_rounders_count INT NOT NULL DEFAULT 0,
    total_rating_sum NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    CONSTRAINT uq_room_team UNIQUE (room_id, team_id)
);
CREATE INDEX IF NOT EXISTS idx_room_team_states_room ON room_team_states(room_id);

CREATE TABLE IF NOT EXISTS room_squad_entries (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES game_rooms(id) ON DELETE CASCADE,
    team_id BIGINT NOT NULL REFERENCES teams(id),
    player_id BIGINT NOT NULL REFERENCES players(id),
    purchase_price NUMERIC(12, 2) NOT NULL,
    acquired_by_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    acquired_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_room_player_squad UNIQUE (room_id, player_id)
);
CREATE INDEX IF NOT EXISTS idx_room_squad_entries_room_team ON room_squad_entries(room_id, team_id);

CREATE TABLE IF NOT EXISTS room_chat_messages (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES game_rooms(id) ON DELETE CASCADE,
    sender_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    sender_name VARCHAR(120) NOT NULL,
    message_type VARCHAR(20) NOT NULL DEFAULT 'CHAT' CHECK (message_type IN ('CHAT', 'SYSTEM')),
    content VARCHAR(400) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_room_chat_room_time ON room_chat_messages(room_id, created_at DESC);

