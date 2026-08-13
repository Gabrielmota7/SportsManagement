-- Estatisticas adicionais (pesquisa: goleiro precisa de defesas/gols
-- sofridos no futebol; ataque, defesa e levantamento sao mais centrais
-- que so "pontos" no volei).
INSERT INTO stat_definitions (sport_id, code, label, aggregation, higher_is_better, sort_order)
SELECT s.id, v.code, v.label, v.agg::stat_aggregation, v.hib, v.ord
FROM sports s JOIN (VALUES
    ('FOOTBALL','SAVES','Defesas','SUM',TRUE,5),
    ('FOOTBALL','GOALS_CONCEDED','Gols Sofridos','SUM',FALSE,6),
    ('VOLLEYBALL','KILLS','Ataques','SUM',TRUE,6),
    ('VOLLEYBALL','DIGS','Defesas','SUM',TRUE,7),
    ('VOLLEYBALL','ASSISTS','Assistências','SUM',TRUE,8)
) AS v(sport_code, code, label, agg, hib, ord) ON v.sport_code = s.code;

-- Time de quem fez a estatistica naquela partida — evita ter que descobrir
-- via match_participants toda vez que monta um ranking por time/campeonato.
-- Tabela nunca teve nenhuma linha ate agora (sem codigo tocava nela), entao
-- NOT NULL direto, sem precisar de backfill.
ALTER TABLE match_player_stats ADD COLUMN team_id UUID NOT NULL REFERENCES teams(id);

-- Premio do campeonato: com stat_def_id = sugestao vinda de uma estatistica
-- rankeavel (o criador ve o ranking e confirma); sem stat_def_id = categoria
-- livre que o criador inventou e escolheu o vencedor na mao. So depois do
-- campeonato terminar (ver ChampionshipService.createAward).
CREATE TABLE championship_awards (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    championship_id UUID NOT NULL REFERENCES championships(id) ON DELETE CASCADE,
    title           TEXT NOT NULL,
    stat_def_id     INTEGER REFERENCES stat_definitions(id),
    winner_user_id  UUID NOT NULL REFERENCES users(id),
    winner_team_id  UUID NOT NULL REFERENCES teams(id),
    created_by      UUID NOT NULL REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_awards_championship ON championship_awards (championship_id);
CREATE INDEX idx_awards_winner ON championship_awards (winner_user_id);

-- Colocacao final de um time num campeonato — SO gerada pelo sistema
-- quando o campeonato termina (nunca por usuario, ver
-- ChampionshipService.finish). E a "conquista" da aba do time.
CREATE TABLE team_achievements (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    championship_id UUID NOT NULL REFERENCES championships(id) ON DELETE CASCADE,
    team_id         UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    placement       SMALLINT NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (championship_id, team_id)
);
CREATE INDEX idx_achievements_team ON team_achievements (team_id);

-- Opcao escolhida na criacao do campeonato: so faz sentido em KNOCKOUT/
-- GROUP_KNOCKOUT. Quando ligada, os dois perdedores de semifinal jogam
-- entre si pelo 3o lugar em vez de dividir a posicao.
ALTER TABLE championships ADD COLUMN third_place_match BOOLEAN NOT NULL DEFAULT FALSE;
