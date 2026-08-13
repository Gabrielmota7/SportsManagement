-- =====================================================================
-- V6 — Liga partidas a campeonatos. matches.championship_id ja existia
-- desde a V1, so faltava a FK e a checagem de consistencia com `kind`.
-- =====================================================================

ALTER TABLE matches ADD CONSTRAINT matches_championship_id_fkey
    FOREIGN KEY (championship_id) REFERENCES championships(id);

-- kind e championship_id sempre andam juntos.
ALTER TABLE matches ADD CONSTRAINT match_kind_championship_consistency CHECK (
    (kind = 'CHAMPIONSHIP' AND championship_id IS NOT NULL) OR
    (kind = 'FRIENDLY' AND championship_id IS NULL)
);

CREATE INDEX idx_matches_championship ON matches (championship_id)
    WHERE championship_id IS NOT NULL;
