-- =====================================================================
-- V4 — email: CITEXT -> TEXT + indice unico case-insensitive
--
-- CITEXT parecia a escolha certa pra email (comparacao case-insensitive
-- de graca), mas o driver JDBC reporta o tipo da coluna como Types.OTHER,
-- e o Hibernate/PostgreSQLDialect resolve OTHER para um binder BINARIO
-- (VarbinaryJdbcType) na hora de montar `WHERE email = ?` — quebra toda
-- query por email com "Could not convert 'java.lang.String' to '[B'".
-- TEXT normal + indice unico em lower(email) da o mesmo resultado
-- (unicidade e busca case-insensitive) sem exigir nenhum JdbcType custom.
-- =====================================================================

ALTER TABLE users DROP CONSTRAINT users_email_key;
ALTER TABLE users ALTER COLUMN email TYPE TEXT;
CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));
