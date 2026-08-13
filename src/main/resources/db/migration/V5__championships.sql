-- =====================================================================
-- V5 — Campeonatos (esqueleto): campeonato, comissao, convite de time,
-- inscritos por time. Sorteio, partida de campeonato e regra de votacao
-- propria ficam para fatias futuras.
-- =====================================================================

CREATE TYPE championship_role        AS ENUM ('ADMIN', 'MODERATOR');
CREATE TYPE championship_team_status AS ENUM ('PENDING', 'ACCEPTED', 'DECLINED', 'REVOKED');
CREATE TYPE championship_status      AS ENUM ('REGISTRATION', 'IN_PROGRESS', 'FINISHED');

CREATE TABLE championships (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name               TEXT NOT NULL,
    sport_id           SMALLINT NOT NULL REFERENCES sports(id),
    logo_url           TEXT,
    min_roster_size    SMALLINT NOT NULL,
    max_roster_size    SMALLINT NOT NULL,
    status             championship_status NOT NULL DEFAULT 'REGISTRATION',
    created_by         UUID NOT NULL REFERENCES users(id),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at         TIMESTAMPTZ,
    CONSTRAINT championship_roster_range CHECK (min_roster_size >= 1 AND max_roster_size >= min_roster_size)
);

CREATE TABLE championship_staff (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    championship_id UUID NOT NULL REFERENCES championships(id) ON DELETE CASCADE,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role            championship_role NOT NULL,
    added_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (championship_id, user_id)
);
-- Exatamente um ADMIN por campeonato (o criador) — mesmo padrao de uq_team_head_coach.
CREATE UNIQUE INDEX uq_championship_admin ON championship_staff (championship_id) WHERE role = 'ADMIN';

CREATE TABLE championship_team_entries (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    championship_id UUID NOT NULL REFERENCES championships(id) ON DELETE CASCADE,
    team_id         UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    status          championship_team_status NOT NULL DEFAULT 'PENDING',
    invited_by      UUID NOT NULL REFERENCES users(id),
    responded_by    UUID REFERENCES users(id),
    responded_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (championship_id, team_id)
);
CREATE INDEX idx_championship_entries_team ON championship_team_entries (team_id) WHERE status = 'PENDING';

CREATE TABLE championship_roster_entries (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    championship_id UUID NOT NULL REFERENCES championships(id) ON DELETE CASCADE,
    team_id         UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    registered_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (championship_id, team_id, user_id)
);

-- Time temporario = linha normal em teams, so marcada como tal. Reaproveita
-- todo o resto (escalacao, participacao em partida, historico) de graca.
ALTER TABLE teams ADD COLUMN is_temporary BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE teams ADD COLUMN temp_for_championship_id UUID REFERENCES championships(id);
ALTER TABLE teams ADD CONSTRAINT temp_team_has_championship CHECK (
    (is_temporary AND temp_for_championship_id IS NOT NULL) OR
    (NOT is_temporary AND temp_for_championship_id IS NULL)
);

-- Time temporario nao aparece em busca normal.
DROP INDEX idx_teams_search;
CREATE INDEX idx_teams_search ON teams USING gin (name gin_trgm_ops)
    WHERE deleted_at IS NULL AND is_temporary = FALSE;
