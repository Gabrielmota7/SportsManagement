ALTER TABLE users ADD COLUMN nickname TEXT;

-- Mesma solucao ja usada pro email (V4): TEXT + indice funcional lower(),
-- nao CITEXT (quebrou o binding do Hibernate da ultima vez). NULL nao
-- colide com NULL em indice unico do Postgres, entao usuario sem apelido
-- nao tem problema nenhum.
CREATE UNIQUE INDEX uq_users_nickname_lower ON users (lower(nickname));
