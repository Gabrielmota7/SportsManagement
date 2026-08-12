-- =====================================================================
-- V1 — Schema core do MVP
-- Mudancas em relacao a proposta inicial:
--   * CPF removido por completo. Identidade = google_sub.
--   * Idade minima de 16 anos; categorias de base desativadas via tabela.
--   * Quorum de 4 votos para exibir media de colegas.
--   * Campeonatos entram na V2; matches.championship_id ja existe (sem FK).
-- =====================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "citext";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";

CREATE TYPE gender             AS ENUM ('MALE', 'FEMALE', 'MIXED');
CREATE TYPE team_member_role   AS ENUM ('HEAD_COACH', 'ASSISTANT_COACH', 'ATHLETE');
CREATE TYPE membership_status  AS ENUM ('PENDING', 'ACTIVE', 'INACTIVE', 'REMOVED');
CREATE TYPE match_kind         AS ENUM ('FRIENDLY', 'CHAMPIONSHIP');
CREATE TYPE match_status       AS ENUM ('SCHEDULED', 'IN_PROGRESS', 'FINISHED', 'CANCELLED');
CREATE TYPE voting_status      AS ENUM ('NOT_OPEN', 'OPEN', 'CLOSED');
CREATE TYPE lineup_role        AS ENUM ('STARTER', 'BENCH', 'ABSENT');
CREATE TYPE absence_reason     AS ENUM ('NO_SHOW', 'INJURED', 'SUSPENDED', 'EXCUSED');
CREATE TYPE voter_role         AS ENUM ('ATHLETE', 'COACH', 'REFEREE');
CREATE TYPE profile_visibility AS ENUM ('PUBLIC', 'PRIVATE');
CREATE TYPE stat_data_type     AS ENUM ('INTEGER', 'DECIMAL', 'PERCENTAGE');
CREATE TYPE stat_aggregation   AS ENUM ('SUM', 'AVG', 'MAX');

-- ---------------------------------------------------------------- users
CREATE TABLE users (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    google_sub         TEXT UNIQUE,
    email              CITEXT UNIQUE,
    display_name       TEXT NOT NULL,
    photo_url          TEXT,
    gender             gender,
    birth_date         DATE,                 -- obrigatorio no onboarding; nunca exibido
    profile_visibility profile_visibility NOT NULL DEFAULT 'PUBLIC',
    is_coach           BOOLEAN NOT NULL DEFAULT FALSE,
    is_athlete         BOOLEAN NOT NULL DEFAULT FALSE,
    onboarding_done_at TIMESTAMPTZ,
    anonymized_at      TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT users_onboarded_has_role
        CHECK (onboarding_done_at IS NULL OR is_coach OR is_athlete),
    CONSTRAINT users_onboarded_has_birth_date
        CHECK (onboarding_done_at IS NULL OR birth_date IS NOT NULL)
);
-- A idade minima e validada na aplicacao (AgePolicy), nao em CHECK:
-- CHECK com current_date nao e imutavel e quebraria pg_dump/restore.
CREATE INDEX idx_users_name_search ON users USING gin (display_name gin_trgm_ops)
    WHERE profile_visibility = 'PUBLIC' AND anonymized_at IS NULL;

CREATE TABLE refresh_tokens (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash   BYTEA NOT NULL UNIQUE,
    device_label TEXT,
    expires_at   TIMESTAMPTZ NOT NULL,
    revoked_at   TIMESTAMPTZ,
    replaced_by  UUID REFERENCES refresh_tokens(id),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_refresh_active ON refresh_tokens (user_id) WHERE revoked_at IS NULL;

-- Marco Civil Art. 15: registros de acesso, sem conteudo.
CREATE TABLE access_logs (
    id          BIGSERIAL PRIMARY KEY,
    user_id     UUID REFERENCES users(id) ON DELETE SET NULL,
    ip_address  INET NOT NULL,
    user_agent  TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_access_logs_time ON access_logs (occurred_at);

-- ------------------------------------------------------------- catalogo
CREATE TABLE sports (
    id                 SMALLSERIAL PRIMARY KEY,
    code               TEXT NOT NULL UNIQUE,
    name               TEXT NOT NULL,
    requires_team      BOOLEAN NOT NULL DEFAULT TRUE,
    default_squad_size SMALLINT,
    is_active          BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE sport_positions (
    id         SERIAL PRIMARY KEY,
    sport_id   SMALLINT NOT NULL REFERENCES sports(id) ON DELETE CASCADE,
    code       TEXT NOT NULL,
    name       TEXT NOT NULL,
    sort_order SMALLINT NOT NULL DEFAULT 0,
    UNIQUE (sport_id, code)
);

CREATE TABLE stat_definitions (
    id               SERIAL PRIMARY KEY,
    sport_id         SMALLINT NOT NULL REFERENCES sports(id) ON DELETE CASCADE,
    code             TEXT NOT NULL,
    label            TEXT NOT NULL,
    data_type        stat_data_type NOT NULL DEFAULT 'INTEGER',
    aggregation      stat_aggregation NOT NULL DEFAULT 'SUM',
    higher_is_better BOOLEAN NOT NULL DEFAULT TRUE,
    is_rankable      BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order       SMALLINT NOT NULL DEFAULT 0,
    UNIQUE (sport_id, code)
);

-- Categorias etarias: ligar/desligar sem deploy.
-- Sub-15 e abaixo entram como is_active = FALSE.
CREATE TABLE age_categories (
    code       TEXT PRIMARY KEY,
    label      TEXT NOT NULL,
    min_age    SMALLINT,
    max_age    SMALLINT,
    is_active  BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order SMALLINT NOT NULL DEFAULT 0
);

-- --------------------------------------------------------------- teams
CREATE TABLE teams (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name          TEXT NOT NULL,
    sport_id      SMALLINT NOT NULL REFERENCES sports(id),
    logo_url      TEXT,
    gender        gender NOT NULL DEFAULT 'MIXED',
    category      TEXT NOT NULL DEFAULT 'ADULT' REFERENCES age_categories(code),
    city          TEXT,
    owner_user_id UUID NOT NULL REFERENCES users(id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at    TIMESTAMPTZ,
    CONSTRAINT team_name_len CHECK (char_length(name) BETWEEN 2 AND 60)
);
CREATE INDEX idx_teams_owner  ON teams (owner_user_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_teams_search ON teams USING gin (name gin_trgm_ops) WHERE deleted_at IS NULL;

CREATE TABLE team_members (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    team_id       UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    user_id       UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role          team_member_role NOT NULL,
    status        membership_status NOT NULL DEFAULT 'ACTIVE',
    jersey_number SMALLINT,
    position_id   INTEGER REFERENCES sport_positions(id),
    joined_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    left_at       TIMESTAMPTZ,
    UNIQUE (team_id, user_id),
    CONSTRAINT jersey_range CHECK (jersey_number IS NULL OR jersey_number BETWEEN 0 AND 99)
);
CREATE UNIQUE INDEX uq_team_jersey ON team_members (team_id, jersey_number)
    WHERE status = 'ACTIVE' AND jersey_number IS NOT NULL;
CREATE UNIQUE INDEX uq_team_head_coach ON team_members (team_id)
    WHERE role = 'HEAD_COACH' AND status = 'ACTIVE';
CREATE INDEX idx_team_members_user ON team_members (user_id) WHERE status = 'ACTIVE';

CREATE TABLE team_invites (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    team_id           UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    token_hash        BYTEA NOT NULL UNIQUE,     -- SHA-256. O token em claro nunca e persistido.
    created_by        UUID NOT NULL REFERENCES users(id),
    role_granted      team_member_role NOT NULL DEFAULT 'ATHLETE',
    requires_approval BOOLEAN NOT NULL DEFAULT TRUE,
    max_uses          INTEGER,
    use_count         INTEGER NOT NULL DEFAULT 0,
    expires_at        TIMESTAMPTZ NOT NULL,
    revoked_at        TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT invite_uses_ok CHECK (max_uses IS NULL OR use_count <= max_uses)
);
CREATE INDEX idx_invites_team_active ON team_invites (team_id) WHERE revoked_at IS NULL;

CREATE TABLE team_invite_redemptions (
    invite_id   UUID NOT NULL REFERENCES team_invites(id) ON DELETE CASCADE,
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    redeemed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (invite_id, user_id)
);

-- ------------------------------------------------------------- matches
CREATE TABLE matches (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sport_id         SMALLINT NOT NULL REFERENCES sports(id),
    kind             match_kind NOT NULL DEFAULT 'FRIENDLY',
    championship_id  UUID,                       -- FK adicionada na V2
    home_team_id     UUID NOT NULL REFERENCES teams(id),
    away_team_id     UUID REFERENCES teams(id),  -- adversario cadastrado
    away_team_name   TEXT,                       -- adversario avulso, nao cadastrado
    scheduled_at     TIMESTAMPTZ NOT NULL,
    location         TEXT,
    status           match_status NOT NULL DEFAULT 'SCHEDULED',
    home_score       SMALLINT,
    away_score       SMALLINT,
    finished_at      TIMESTAMPTZ,
    voting_status    voting_status NOT NULL DEFAULT 'NOT_OPEN',
    voting_opens_at  TIMESTAMPTZ,
    voting_closes_at TIMESTAMPTZ,
    chat_closes_at   TIMESTAMPTZ,
    created_by       UUID NOT NULL REFERENCES users(id),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),

    -- Exatamente uma forma de identificar o adversario.
    CONSTRAINT match_opponent_xor CHECK (
        (away_team_id IS NOT NULL AND away_team_name IS NULL) OR
        (away_team_id IS NULL     AND away_team_name IS NOT NULL)
    ),
    CONSTRAINT match_teams_differ CHECK (home_team_id IS DISTINCT FROM away_team_id),
    CONSTRAINT match_score_pair CHECK (
        (home_score IS NULL) = (away_score IS NULL)
    )
);
CREATE INDEX idx_matches_home    ON matches (home_team_id, scheduled_at DESC);
CREATE INDEX idx_matches_away    ON matches (away_team_id, scheduled_at DESC) WHERE away_team_id IS NOT NULL;
CREATE INDEX idx_matches_voting  ON matches (voting_closes_at) WHERE voting_status = 'OPEN';

CREATE TABLE match_participants (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id       UUID NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    user_id        UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    team_id        UUID NOT NULL REFERENCES teams(id),
    lineup_role    lineup_role NOT NULL,
    absence_reason absence_reason,
    position_id    INTEGER REFERENCES sport_positions(id),
    jersey_number  SMALLINT,
    UNIQUE (match_id, user_id),
    CONSTRAINT absence_reason_consistency CHECK (
        (lineup_role = 'ABSENT') = (absence_reason IS NOT NULL)
    )
);
CREATE INDEX idx_participants_user ON match_participants (user_id);

CREATE TABLE match_player_stats (
    match_id    UUID NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    stat_def_id INTEGER NOT NULL REFERENCES stat_definitions(id),
    value       NUMERIC(10,2) NOT NULL,
    updated_by  UUID REFERENCES users(id),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (match_id, user_id, stat_def_id),
    CONSTRAINT stat_non_negative CHECK (value >= 0)
);
CREATE INDEX idx_stats_ranking ON match_player_stats (stat_def_id, user_id) INCLUDE (value);

-- -------------------------------------------------------------- voting
CREATE TABLE performance_votes (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id       UUID NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    target_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    voter_user_id  UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    voter_role     voter_role NOT NULL,
    weight         SMALLINT NOT NULL,   -- congelado no momento do voto
    score          NUMERIC(3,1) NOT NULL,
    comment        TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (match_id, voter_user_id, target_user_id),
    CONSTRAINT score_range        CHECK (score >= 1 AND score <= 10),
    CONSTRAINT no_self_vote       CHECK (voter_user_id <> target_user_id),
    CONSTRAINT comment_only_coach CHECK (comment IS NULL OR voter_role = 'COACH'),
    CONSTRAINT weight_positive    CHECK (weight > 0)
);
CREATE INDEX idx_votes_target ON performance_votes (target_user_id, created_at DESC);
CREATE INDEX idx_votes_match  ON performance_votes (match_id);

-- Cache do resultado. Recalculado a cada voto (quorum = 4 para peer_avg).
CREATE TABLE match_rating_summary (
    match_id        UUID NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    peer_avg        NUMERIC(4,2),
    peer_vote_count SMALLINT NOT NULL DEFAULT 0,
    coach_score     NUMERIC(3,1),
    coach_comment   TEXT,
    referee_score   NUMERIC(3,1),
    weighted_avg    NUMERIC(4,2),
    total_weight    SMALLINT NOT NULL DEFAULT 0,
    computed_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (match_id, user_id)
);

-- -------------------------------------------------- push e moderacao
CREATE TABLE devices (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    fcm_token    TEXT NOT NULL UNIQUE,
    platform     TEXT NOT NULL,
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE notification_preferences (
    user_id           UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    notification_type TEXT NOT NULL,
    enabled           BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (user_id, notification_type)
);

CREATE TABLE content_reports (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_id UUID NOT NULL REFERENCES users(id),
    target_type TEXT NOT NULL,
    target_id   UUID NOT NULL,
    reason      TEXT NOT NULL,
    resolved_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE user_blocks (
    blocker_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    blocked_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (blocker_id, blocked_id),
    CONSTRAINT no_self_block CHECK (blocker_id <> blocked_id)
);

-- ShedLock
CREATE TABLE shedlock (
    name       VARCHAR(64) PRIMARY KEY,
    lock_until TIMESTAMP NOT NULL,
    locked_at  TIMESTAMP NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);

-- ------------------------------------------------- anonimizacao (LGPD)
CREATE OR REPLACE FUNCTION anonymize_user(p_user_id UUID) RETURNS VOID AS $$
BEGIN
    UPDATE users SET
        google_sub = NULL, email = NULL, photo_url = NULL, birth_date = NULL,
        display_name = 'Atleta #' || substr(p_user_id::text, 1, 8),
        profile_visibility = 'PRIVATE',
        anonymized_at = now()
    WHERE id = p_user_id;

    UPDATE performance_votes SET comment = NULL WHERE voter_user_id = p_user_id;
    UPDATE match_rating_summary SET coach_comment = NULL WHERE user_id = p_user_id;
    DELETE FROM refresh_tokens WHERE user_id = p_user_id;
    DELETE FROM devices        WHERE user_id = p_user_id;
    UPDATE team_members SET status = 'REMOVED', left_at = now() WHERE user_id = p_user_id;
END; $$ LANGUAGE plpgsql;
