ALTER TYPE championship_format ADD VALUE 'GROUP_KNOCKOUT';

ALTER TABLE championships
    ADD COLUMN auto_start_knockout_phase BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN qualifiers_per_group SMALLINT,
    -- Quantas rodadas a fase de grupos ja consumiu, pra fase final pos-grupos
    -- continuar contando data a partir dali (round 1 do mata-mata nao reinicia
    -- a contagem de round_interval_days do zero). Null = sem deslocamento
    -- (mata-mata puro, sem fase de grupos antes).
    ADD COLUMN knockout_round_offset SMALLINT;

-- Preenchidos no sorteio (POST .../draw) so quando format = GROUP_KNOCKOUT.
-- draw_order eh a posicao do time no embaralhamento original do sorteio,
-- usada como desempate final na classificacao do grupo.
ALTER TABLE championship_team_entries
    ADD COLUMN group_index SMALLINT,
    ADD COLUMN draw_order SMALLINT;

-- Distingue partida de fase de grupos (group_index preenchido) de partida
-- de mata-mata dentro do mesmo campeonato GROUP_KNOCKOUT, ja que as duas
-- fases numeram round a partir de 1.
ALTER TABLE matches
    ADD COLUMN group_index SMALLINT;
