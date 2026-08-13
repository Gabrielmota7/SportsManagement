# sportsapp-api

Backend Kotlin + Spring Boot 3. Fatia vertical do MVP: autenticação (Google
OAuth e email+senha), onboarding, equipes e convites, partidas (criação,
escalação, ausências, placar), votação de desempenho em amistosos (colegas
+ técnico, com quórum e média ponderada) e o esqueleto de campeonatos
(comissão, convite de time, time temporário, inscritos por time).

## Rodar

```bash
cp .env.example .env      # preencha GOOGLE_CLIENT_IDS e JWT_SECRET
docker compose up -d db
./gradlew bootRun
```

O Flyway cria o schema no primeiro boot. O Hibernate está em `ddl-auto: validate` —
o schema é do Flyway, nunca do ORM.

## Endpoints

| Método | Rota | Auth | Observação |
|---|---|---|---|
| POST | `/api/v1/auth/google` | — | Login e cadastro. `created: true` se conta nova |
| POST | `/api/v1/auth/register` | — | Cadastro por email+senha. Conta liberada na hora |
| POST | `/api/v1/auth/login` | — | Erro genérico sempre, não revela qual caso falhou |
| POST | `/api/v1/auth/refresh` | — | Rotação de refresh token |
| POST | `/api/v1/auth/logout` | Bearer | Revoga todas as sessões |
| POST | `/api/v1/auth/password-reset/request` | — | Sempre `204`, com ou sem conta |
| POST | `/api/v1/auth/password-reset/confirm` | — | Troca a senha e revoga sessões antigas |
| POST | `/api/v1/auth/email/verify` | — | Consome o token, marca `email_verified_at` |
| POST | `/api/v1/users/me/email/resend-verification` | Bearer | Reenvia; `409` se já verificado |
| POST | `/api/v1/users/me/onboarding` | Bearer | Papel + data de nascimento (gate de 16 anos) |
| POST | `/api/v1/teams` | Bearer | Criador vira `HEAD_COACH` |
| GET | `/api/v1/teams/{id}` | Bearer | Lista de membros filtrada por privacidade |
| POST | `/api/v1/teams/{id}/invite-link` | Bearer | Comissão técnica apenas |
| POST | `/api/v1/teams/{id}/join` | Bearer | Idempotente. Token vai no body |
| POST | `/api/v1/teams/{id}/matches` | Bearer | Cria partida. Equipe da URL é a mandante |
| GET | `/api/v1/teams/{id}/matches` | Bearer | Partidas onde a equipe é mandante ou visitante |
| GET | `/api/v1/matches/{id}` | Bearer | Escalação só aparece para quem é da equipe |
| PUT | `/api/v1/matches/{id}/lineup` | Bearer | Escalação e ausências. Só com partida `SCHEDULED` |
| POST | `/api/v1/matches/{id}/finish` | Bearer | Placar final, marca a partida `FINISHED`. Abre a votação sozinha |
| POST | `/api/v1/matches/{id}/votes` | Bearer | Voto de colega ou de técnico. Idempotente por votante+alvo |
| GET | `/api/v1/matches/{id}/ratings` | Bearer | Resumo agregado por atleta. Nunca expõe voto individual |
| POST | `/api/v1/championships` | Bearer | Criador vira `ADMIN`. Exige `isCoach` |
| GET | `/api/v1/championships/{id}` | Bearer | Comissão, times por status, contagem de inscritos |
| DELETE | `/api/v1/championships/{id}` | Bearer | Comportamento por status — ver decisões abaixo |
| POST | `/api/v1/championships/{id}/start` | Bearer | `REGISTRATION` → `IN_PROGRESS`. Trava inscrições |
| POST | `/api/v1/championships/{id}/finish` | Bearer | `IN_PROGRESS` → `FINISHED`. Estado terminal |
| POST | `/api/v1/championships/{id}/moderators` | Bearer | Só `ADMIN`. Limite de 8 na comissão |
| DELETE | `/api/v1/championships/{id}/moderators/{userId}` | Bearer | Só `ADMIN`. Não remove o `ADMIN` |
| POST | `/api/v1/championships/{id}/teams/invite` | Bearer | Comissão do campeonato convida um time real |
| POST | `/api/v1/championships/{id}/teams/{teamId}/respond` | Bearer | Só comissão do time convidado decide |
| GET | `/api/v1/teams/{id}/championship-invites` | Bearer | Convites pendentes — substitui notificação por ora |
| POST | `/api/v1/championships/{id}/temporary-teams` | Bearer | Cria o time avulso E já inscreve o elenco |
| PUT | `/api/v1/championships/{id}/teams/{teamId}/roster` | Bearer | Só técnico do time real. Dentro do min/max |

## Decisões que valem conhecer antes de mexer

**CPF não existe no sistema.** Identidade é o `sub` do Google. Se alguém pedir para
"só adicionar o campo", leia a avaliação técnica primeiro — hash de CPF é reversível
por força bruta e o campo traz obrigações de LGPD que hoje não existem.

**Idade mínima: 16 anos**, validada em `AgePolicy` durante o onboarding. As categorias
de base estão em `age_categories` com `is_active = FALSE` — reativar é `UPDATE`, sem
deploy. Mas reativar de verdade exige fluxo de responsável legal, não só o UPDATE.

**Quórum de 4 votos** antes de expor qualquer média. Abaixo disso a média identifica
quem votou o quê. A média atualiza a cada voto novo (decisão de produto), e o
arredondamento em `peer-avg-rounding: 0.5` reduz a dedução por diferença.

**Média ponderada divide pela soma dos pesos**, não pela contagem de votos. Ver
`RatingCalculatorTest` — o primeiro teste existe justamente para travar essa regressão.

**Token de convite vai no body, nunca na URL.** URL entra em log de acesso, em
header `Referer` e no histórico do navegador. O banco guarda só o SHA-256.

**`findByTokenHashForUpdate` usa lock pessimista** de propósito: dois atletas clicando
no mesmo link no mesmo instante furariam o `max_uses` sem ele.

**Escalação só é editável com a partida `SCHEDULED`.** Depois de `FINISHED`/`CANCELLED`
a lista de presença vira histórico; reabrir escalação de uma partida já ocorrida
mudaria o que votação e estatísticas enxergam depois.

**Placar exige comissão técnica de uma das duas equipes.** `MatchService.actingTeamId`
procura o ator entre mandante e visitante — se nenhuma das duas o reconhecer como
técnico ativo, `403 NOT_TEAM_STAFF`. Times avulsos (`away_team_name`) nunca têm essa
opção porque não têm usuário algum no sistema.

**Votação de amistoso abre e fecha sozinha.** Ao finalizar a partida, `voting_status`
vira `OPEN` por `app.rules.voting-window-hours` (72h por padrão); um job agendado
(`VotingWindowScheduler`, protegido por `ShedLock` — tabela `shedlock` já existia
na V1 esperando por isso) fecha quem passou do prazo. Nenhum passo manual do técnico.

**Só quem jogou vota, e só no próprio time.** `VotingService.resolveVoterRoleAndWeight`
decide o papel pela comissão técnica/participação na partida, não por um campo
solto — se o ator é técnico ativo do time do alvo, vota como `COACH`; senão, se
participou (não `ABSENT`) no mesmo time do alvo, vota como `ATHLETE`. Isso já barra
voto cruzado entre adversários sem checagem extra. Comentário é exclusivo de quem
vota como técnico (`CHECK comment_only_coach` do banco).

**`GET /matches/{id}/ratings` nunca devolve o voto individual**, só o resumo
agregado (`match_rating_summary`) — de propósito, para não furar o anonimato que
o quórum de 4 votos existe pra proteger.

**Em campeonato a régua de voto muda** (decisão já tomada, ainda não implementada):
atleta continua votando e dá pra ver no histórico da partida, mas essa nota fica
interna e não entra na média oficial — só adm/moderador do campeonato e técnico
contam pra média que define quem teve melhor desempenho. Ver seção de campeonato
abaixo antes de mexer em `VoterRole`/`RatingCalculator` pensando nesse caso.

**`email` é `TEXT`, não `CITEXT`** (mudou na V4). CITEXT parecia a escolha óbvia
pra comparação case-insensitive de graça, mas o driver reporta o tipo da coluna
como `Types.OTHER`, e o `PostgreSQLDialect` do Hibernate resolve `OTHER` pra um
binder **binário** — todo `WHERE email = ?` quebrava com
`Could not convert 'java.lang.String' to '[B'`. A validação de schema passava
(só compara tipo, não faz bind), então isso só apareceu testando de verdade
contra Postgres, não no `compileKotlin`/testes unitários. Unicidade e busca
case-insensitive agora vêm do índice `uq_users_email_lower (lower(email))` +
`UserRepository.findByEmail` com `lower()` explícito no JPQL — nunca declare
esse campo como `String` puro esperando o Postgres tratar case por conta própria.

**Registro por email nunca "adota" uma conta que já existe** (Google ou manual)
— sempre `409 EMAIL_ALREADY_REGISTERED`. O vínculo automático de identidades
só acontece na direção oposta: login com Google reconhecendo uma conta manual
pelo mesmo email (Google já provou posse do email via `email_verified`). Deixar
o registro vincular por email abriria sequestro de conta pra quem só sabe o
email alheio — comum, já que muita gente tem email público.

**Sem provedor de email de verdade ainda.** `EmailSender` é a interface pronta
(`LoggingEmailSender` só loga o código no console); trocar por SES/SendGrid/
Resend/SMTP é implementar a interface e trocar o bean, zero mudança em
`AuthService`. Sem rate limiting de tentativas de login/reset também — a única
mitigação hoje é mensagem de erro genérica, que não revela se um email existe.

**Time temporário reaproveita a tabela `teams`** (`is_temporary` +
`temp_for_championship_id`), em vez de um modelo paralelo. Escalação,
participação em partida e histórico funcionam idênticos a um time de verdade,
de graça. Jogador desse time é um `users` sem `google_sub`/`email`/
`password_hash` — mesmo formato que `anonymize_user` já deixa uma conta
excluída, então nada no resto do sistema precisa saber que aquele "atleta"
nunca teve login.

**Entrada de time em campeonato é por convite, não auto-inscrição.** A
comissão do campeonato (`ChampionshipService.inviteTeam`) convida um time
específico; só a comissão técnica **daquele time** decide aceitar ou recusar
(`respondToInvite` exige `teamService.requireStaff`, não
`requireChampionshipStaff`). `GET /teams/{id}/championship-invites` é o jeito
de checar convites pendentes — não existe notificação push ainda (ver abaixo).

**Inscritos de time real: quem escolhe é o técnico, dentro do min/max que o
adm do campeonato define.** Time temporário não passa por essa etapa — seu
elenco nasce junto com o cadastro, já dentro do range (`createTemporaryTeam`
valida o tamanho na hora).

**Campeonato tem ciclo de vida simples e transições manuais**
(`REGISTRATION` → `IN_PROGRESS` → `FINISHED`, sem detecção automática —
ainda não tem partida/chaveamento de campeonato pra detectar sozinho).
Exclusão (`DELETE /championships/{id}`) muda de comportamento pelo status:
livre em `REGISTRATION`, exige `?confirm=true` em `IN_PROGRESS` (o aviso),
e é **sempre bloqueada** em `FINISHED` — nem com confirm. `FINISHED` é
terminal de propósito: o valor de um campeonato é virar histórico
permanente, então uma vez concluído ele não pode mais sumir.

## Próximas fatias

1. **Ligar partidas ao campeonato** (`matches.championship_id`, `kind =
   CHAMPIONSHIP`). Criação manual primeiro (a comissão pode montar
   confrontos na mão, sorteio é opcional) — dá pra fazer sem esperar o
   algoritmo de sorteio.
2. **Sorteio automático de grupos/confrontos** — opcional, o organizador
   também pode montar tudo manualmente. Fatia própria, mais complexa
   (estrutura de grupos/chaveamento).
3. **Regra de votação de campeonato**: atleta vota mas fica "interno" (some
   no histórico da partida, não entra na média oficial); só adm/moderador do
   campeonato + técnico contam pra média que define quem teve melhor
   desempenho.
4. Notificação de verdade (push/FCM) — `devices`/`notification_preferences`
   já existem no schema, sem nenhum código ligado a elas ainda.
5. Busca/diretório de usuários — hoje `POST .../moderators` recebe `userId`
   direto, sem endpoint de busca de pessoas.
6. Estatísticas por jogador e destaques (`match_player_stats` + `stat_definitions`,
   schema já pensado pra isso: `aggregation`, `higher_is_better`, `is_rankable`) —
   artilheiro, assistências, goleiro menos vazado no futebol; pontuador, aces,
   % de recepção no vôlei. Específico por esporte, fatia grande à parte.
7. Histórico de time: retrospecto por campeonato, posições, badges de campeão.

Próxima migration livre é V6 (V3 login manual, V4 fix de `email`, V5 campeonatos).
