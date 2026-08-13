-- =====================================================================
-- V7 — Sorteio automatico: liga (pontos corridos) e mata-mata.
-- =====================================================================

CREATE TYPE championship_format AS ENUM ('LEAGUE', 'KNOCKOUT');

ALTER TABLE championships
    ADD COLUMN format championship_format NOT NULL DEFAULT 'LEAGUE',
    ADD COLUMN double_round_robin BOOLEAN NOT NULL DEFAULT FALSE,
    -- gravados no sorteio; permitem calcular data de rodada futura do mata-mata
    -- bem depois da chamada original de POST .../draw.
    ADD COLUMN draw_start_date TIMESTAMPTZ,
    ADD COLUMN round_interval_days SMALLINT;

ALTER TABLE matches
    ADD COLUMN round SMALLINT,                    -- rodada da liga ou fase do mata-mata; null em amistoso
    ADD COLUMN requires_winner BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN winner_team_id UUID REFERENCES teams(id);

-- Uma entrada por posicao do chaveamento. Round 1 tem bracketSize/2 entradas
-- (algumas com away_team_id nulo = bye, sem partida). Rodadas seguintes
-- nascem vazias e sao preenchidas conforme as rodadas anteriores terminam.
CREATE TABLE championship_bracket_entries (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    championship_id UUID NOT NULL REFERENCES championships(id) ON DELETE CASCADE,
    round           SMALLINT NOT NULL,
    position        SMALLINT NOT NULL,
    home_team_id    UUID REFERENCES teams(id),
    away_team_id    UUID REFERENCES teams(id),
    match_id        UUID REFERENCES matches(id),
    UNIQUE (championship_id, round, position)
);
CREATE INDEX idx_bracket_entries_match ON championship_bracket_entries (match_id) WHERE match_id IS NOT NULL;
