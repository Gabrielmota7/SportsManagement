INSERT INTO sports (code, name, requires_team, default_squad_size) VALUES
    ('FOOTBALL',         'Futebol',        TRUE,  11),
    ('VOLLEYBALL',       'Vôlei',          TRUE,   6),
    ('BEACH_VOLLEYBALL', 'Vôlei de Praia', FALSE,  2);

-- Categorias: Sub-15 e abaixo ficam inativas (decisao de produto, ago/2026).
-- Reativar = UPDATE age_categories SET is_active = TRUE, sem deploy.
INSERT INTO age_categories (code, label, min_age, max_age, is_active, sort_order) VALUES
    ('SUB_13',    'Sub-13',       NULL, 12,   FALSE, 1),
    ('SUB_15',    'Sub-15',       NULL, 14,   FALSE, 2),
    ('SUB_17',    'Sub-17',       16,   16,   TRUE,  3),
    ('SUB_20',    'Sub-20',       16,   19,   TRUE,  4),
    ('ADULT',     'Adulto',       16,   NULL, TRUE,  5),
    ('MASTER_40', 'Master 40+',   40,   NULL, TRUE,  6);

INSERT INTO sport_positions (sport_id, code, name, sort_order)
SELECT s.id, v.code, v.name, v.ord FROM sports s JOIN (VALUES
    ('FOOTBALL','GK','Goleiro',1), ('FOOTBALL','DF','Defensor',2),
    ('FOOTBALL','MF','Meio-campo',3), ('FOOTBALL','FW','Atacante',4),
    ('VOLLEYBALL','SETTER','Levantador',1), ('VOLLEYBALL','OPPOSITE','Oposto',2),
    ('VOLLEYBALL','OUTSIDE','Ponteiro',3), ('VOLLEYBALL','MIDDLE','Central',4),
    ('VOLLEYBALL','LIBERO','Líbero',5)
) AS v(sport_code, code, name, ord) ON v.sport_code = s.code;

INSERT INTO stat_definitions (sport_id, code, label, aggregation, higher_is_better, sort_order)
SELECT s.id, v.code, v.label, v.agg::stat_aggregation, v.hib, v.ord
FROM sports s JOIN (VALUES
    ('FOOTBALL','GOALS','Gols','SUM',TRUE,1),
    ('FOOTBALL','ASSISTS','Assistências','SUM',TRUE,2),
    ('FOOTBALL','YELLOW_CARDS','Cartões Amarelos','SUM',FALSE,3),
    ('FOOTBALL','RED_CARDS','Cartões Vermelhos','SUM',FALSE,4),
    ('VOLLEYBALL','POINTS','Pontos','SUM',TRUE,1),
    ('VOLLEYBALL','BLOCKS','Bloqueios','SUM',TRUE,2),
    ('VOLLEYBALL','ACES','Aces','SUM',TRUE,3),
    ('VOLLEYBALL','ERRORS','Erros','SUM',FALSE,4),
    ('VOLLEYBALL','RECEPTION_PCT','% Acerto Recepção','AVG',TRUE,5)
) AS v(sport_code, code, label, agg, hib, ord) ON v.sport_code = s.code;
