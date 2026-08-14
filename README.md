# sportsapp-api

Backend Kotlin + Spring Boot 3. Fatia vertical do MVP: autenticação (Google
OAuth e email+senha), onboarding, equipes e convites, partidas (criação,
escalação, ausências, placar), votação de desempenho em amistosos (colegas
+ técnico, com quórum e média ponderada) e campeonatos completos até o
sorteio: comissão, convite de time, time temporário, inscritos por time,
partidas manuais e sorteio automático (liga por pontos corridos, mata-mata
ou grupos + mata-mata, com avanço de rodada e transição pra fase final
sozinhos).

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
| GET | `/api/v1/users/me` | Bearer | Perfil do autenticado. Primeira chamada do app ao abrir |
| GET | `/api/v1/users/me/teams` | Bearer | Aba "Meus times". Exclui time temporário de campeonato |
| GET | `/api/v1/users/me/championships` | Bearer | Aba "Meus campeonatos", com `relation` (papel) em cada |
| GET | `/api/v1/users/me/matches?from=&to=` | Bearer | Agenda unificada de todos os times. Ordem ascendente |
| POST | `/api/v1/users/me/onboarding` | Bearer | Papel + data de nascimento (gate de 16 anos) |
| PUT | `/api/v1/users/me/nickname` | Bearer | Só pode ser definido uma vez — `409` se já tem |
| GET | `/api/v1/users/search?q=...` | Bearer | Substring case-insensitive em apelido/nome, só `PUBLIC` |
| POST | `/api/v1/teams` | Bearer | Criador vira `HEAD_COACH` |
| GET | `/api/v1/teams/{id}` | Bearer | Lista de membros filtrada por privacidade |
| POST | `/api/v1/teams/{id}/invite-link` | Bearer | Comissão técnica apenas. `roleGranted` escolhe ATHLETE ou ASSISTANT_COACH — nunca HEAD_COACH |
| GET | `/api/v1/team-invites/{token}/preview` | Bearer | Resolve token → time sem consumir o convite. Alimenta a tela do deep link |
| POST | `/api/v1/teams/{id}/join` | Bearer | Idempotente. Token vai no body. `409 COACH_LIMIT_REACHED` se o convite concede comissão e a pessoa já é técnico no limite |
| GET | `/api/v1/teams/{id}/members/pending` | Bearer | Fila de aprovação — comissão técnica apenas |
| POST | `/api/v1/teams/{id}/members/{userId}/approve` | Bearer | `PENDING` → `ACTIVE`. `409` se não estiver pendente |
| POST | `/api/v1/teams/{id}/members/{userId}/reject` | Bearer | `PENDING` → `REMOVED`. `409` se não estiver pendente |
| POST | `/api/v1/teams/{id}/matches` | Bearer | Cria partida. Equipe da URL é a mandante |
| GET | `/api/v1/teams/{id}/matches` | Bearer | Partidas onde a equipe é mandante ou visitante |
| GET | `/api/v1/matches/{id}` | Bearer | Escalação só aparece para quem é da equipe |
| PUT | `/api/v1/matches/{id}/lineup` | Bearer | Escalação e ausências. Só com partida `SCHEDULED` |
| POST | `/api/v1/matches/{id}/finish` | Bearer | Placar final, marca a partida `FINISHED`. Abre a votação sozinha — `MatchDto` passa a expor `finishedAt`/`votingStatus`/`votingClosesAt` |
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
| POST | `/api/v1/championships/{id}/matches` | Bearer | Criação manual, só entre times `ACCEPTED` |
| GET | `/api/v1/championships/{id}/matches` | Bearer | Partidas do campeonato |
| POST | `/api/v1/championships/{id}/draw` | Bearer | Sorteio — só uma vez, com o campeonato `IN_PROGRESS`. Em `GROUP_KNOCKOUT` exige `groupCount`/`qualifiersPerGroup` no body |
| GET | `/api/v1/championships/{id}/bracket` | Bearer | Chaveamento do mata-mata (`format = KNOCKOUT` ou `GROUP_KNOCKOUT`) |
| POST | `/api/v1/championships/{id}/draw-knockout` | Bearer | Gera a fase final a partir da classificação dos grupos. Só `GROUP_KNOCKOUT`; idempotente (`409` se já gerada) |
| GET | `/api/v1/championships/{id}/standings` | Bearer | Classificação — `LEAGUE` (1 tabela, grupo implícito) e `GROUP_KNOCKOUT` (1 por grupo); `KNOCKOUT` puro não tem |
| GET | `/api/v1/teams/search?q=&sportCode=` | Bearer | Substring case-insensitive no nome, exclui time temporário. `sportCode` filtra opcional |
| POST | `/api/v1/users/me/devices` | Bearer | Registra/atualiza device (upsert por `fcmToken`) |
| DELETE | `/api/v1/users/me/devices?fcmToken=...` | Bearer | Desregistra — token na query, não no path |
| GET | `/api/v1/users/me/notification-preferences` | Bearer | Todos os tipos; sem linha no banco = habilitado |
| PUT | `/api/v1/users/me/notification-preferences/{type}` | Bearer | Liga/desliga um tipo de notificação |
| GET | `/api/v1/sports` | Bearer | Lista de esportes ativos — alimenta o picker de criar time |
| GET | `/api/v1/age-categories` | Bearer | Lista de categorias ativas — alimenta o picker de criar time |
| GET | `/api/v1/sports/{sportCode}/stat-definitions` | Bearer | Estatísticas disponíveis pra esse esporte |
| PUT | `/api/v1/matches/{id}/stats` | Bearer | Só partida `FINISHED`, só comissão de uma das equipes |
| GET | `/api/v1/matches/{id}/stats` | Bearer | Só quem é membro de uma das equipes |
| GET | `/api/v1/championships/{id}/leaderboards` | Bearer | Ranking por estatística rankeável do esporte |
| POST | `/api/v1/championships/{id}/awards` | Bearer | Só depois de `FINISHED`, só comissão |
| GET | `/api/v1/championships/{id}/awards` | Bearer | Público (mesmo nível de ver o campeonato) |
| GET | `/api/v1/teams/{id}/achievements` | Bearer | Colocação em campeonato do próprio app — só o sistema grava |
| GET | `/api/v1/users/{id}/profile` | Bearer | Nota média, estatísticas de carreira, prêmios e conquistas |

## Decisões que valem conhecer antes de mexer

**As rotas `/users/me/*` existem porque o app não conseguia renderizar a
primeira tela.** Até a fatia anterior tudo era busca por id: não havia como
listar meus times, meus campeonatos nem minha agenda, e o próprio usuário
só era conhecido como efeito colateral de `/auth/refresh`. São os campos de
`GET /users/me` (`isCoach`, `onboardingCompleted`, `nickname`) que decidem
qual tela mostrar ao abrir com sessão válida.

**Time temporário de campeonato não aparece em "Meus times".** Ele reusa a
infra de time mas não é um time do usuário — mesma razão pela qual já não
conta no limite do plano (`countBy...IsTemporaryFalse`). Já a **agenda**
inclui os temporários: se você joga/dirige por um deles, a partida é sua.

**Um usuário se liga a um campeonato por três caminhos independentes** —
comissão do campeonato, comissão de um time participante, ou atleta
inscrito. `GET /users/me/championships` devolve `relation` com o mais forte
deles (`ADMIN > MODERATOR > TEAM_STAFF > PLAYER`); é esse campo que decide
o que a UI oferece, em vez de deixar o usuário descobrir por `403`.

**Escalação é visível pra qualquer membro ativo, não só pra comissão.**
`MatchService.detail` decidia isso com `actingTeamId()`, que exige
`isStaff` — na prática o próprio atleta escalado recebia
`participants: null` na partida dele. Pior: `VotingService.ratingsForMatch`
e `StatsService.statsForMatch` já usavam "membro ativo" como critério, então
eram três checagens equivalentes com duas semânticas. Agora as três usam
membership ativa.

**CORS precisa de bean, não só de `.cors { }`.** Sem um
`CorsConfigurationSource` o `.cors { }` do `SecurityConfig` não aplica regra
nenhuma e o navegador bloqueia tudo. Origens vêm de `app.cors.allowed-origins`
(`CORS_ALLOWED_ORIGINS` no ambiente). `allowCredentials = false` de propósito:
a sessão anda em Bearer no header, não em cookie — se um dia o refresh virar
cookie, isso muda e o CSRF volta a ser obrigatório. `allowedHeaders` precisa
listar **todo header customizado que o client manda**, não só
`Authorization`/`Content-Type` — descoberto na Fase 1 do app quando o
`X-Request-Id` do cliente (ver `docs/FRONTEND_PLAN.md`) travou o preflight de
toda chamada autenticada vinda do build web.

**`/actuator/health` era 404.** O `SecurityConfig` liberava a rota desde a V1
mas o `spring-boot-starter-actuator` nunca esteve no classpath. Agora está,
com `probes.enabled` (readiness/liveness pro orquestrador), `show-details:
never` e só `health` exposto — `env`/`beans`/`heapdump` continuam exigindo
autenticação.

**Armadilha conhecida do refresh, pro cliente.** `AuthService.refresh` revoga
**todas** as sessões quando um refresh token já rotacionado é reapresentado
(`REFRESH_TOKEN_REUSED`) — proteção correta contra roubo. Mas o access token
dura 15 min e é normal várias requests expirarem juntas. Qualquer cliente
precisa de **refresh single-flight** (mutex + fila): sem isso, dois refreshes
paralelos deslogam o usuário de todos os dispositivos.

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

**Em campeonato a régua de voto muda, mas isso pode ficar só no front.**
Atleta continua votando e dá pra ver no histórico da partida, mas essa nota
fica interna e não entra na média oficial — só adm/moderador do campeonato e
técnico contam pra média que define quem teve melhor desempenho. Por
enquanto isso é anotado em "Front-End Future Implementations", não em
`RatingCalculator` — o client decide o que exibir como "oficial". Só vira
mudança de backend se não der pra resolver com o dado que já existe.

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
partida de campeonato não fecha status sozinha). Exclusão
(`DELETE /championships/{id}`) muda de comportamento pelo status: livre em
`REGISTRATION`, exige `?confirm=true` em `IN_PROGRESS` (o aviso), e é
**sempre bloqueada** em `FINISHED` — nem com confirm. `FINISHED` é terminal
de propósito: o valor de um campeonato é virar histórico permanente, então
uma vez concluído ele não pode mais sumir.

**Partida de campeonato só entre times `ACCEPTED`**, criada na mão pela
comissão (`ChampionshipService.createMatch`) — permitido em `REGISTRATION`
ou `IN_PROGRESS`, só não depois de `FINISHED`. `MatchService` ganhou
`createChampionshipMatch`/`listForChampionship`, mas autorização e
validação de inscrição ficam inteiramente no `ChampionshipService` — o
método do `MatchService` confia em quem chamou.

**Escalação de partida de campeonato é limitada ao elenco inscrito**
(`championship_roster_entries`), não ao elenco inteiro do time —
`MatchService.setLineup` checa isso extra quando `match.kind ==
CHAMPIONSHIP`. Sem essa checagem o min/max de inscritos da fatia anterior
não teria efeito nenhum na prática, só ficaria bonito no banco.

**Time temporário não conta pro limite de equipes do plano do dono**
(`TeamRepository.countByOwnerUserIdAndDeletedAtIsNullAndIsTemporaryFalse`) —
bug real encontrado testando esta fatia: `createTemporaryTeam` seta
`ownerUserId` pra quem está na comissão do campeonato, e a contagem original
não filtrava `is_temporary`. Sem o filtro, criar dois times avulsos pro
campeonato já deixava o organizador sem conseguir criar a própria equipe.

**Time temporário precisa de um `TeamMember` `HEAD_COACH` pra quem criou** —
outro bug real: `createTemporaryTeam` criava os jogadores mas não colocava
ninguém como comissão técnica do time, então `MatchService.setLineup`/
`finish` (que exigem `teamService`/`actingTeamId` achar um staff ativo)
rejeitavam todo mundo com `403 NOT_TEAM_STAFF` — inclusive quem criou o
time. Corrigido adicionando o criador como `HEAD_COACH` na mesma transação.

**Liga (pontos corridos) usa o método da roda** (*circle method*): embaralha
os times, completa com bye fictício se ímpar, e roda N-1 rodadas fixando o
primeiro time e girando os demais — cada time enfrenta todos os outros
exatamente uma vez. Ida e volta reaproveita as mesmas duplas com mando
invertido, não gera um sorteio novo pro returno.

**Mata-mata: bracketSize é a próxima potência de 2 ≥ N times**, byes
(sempre < bracketSize/2, nunca dois no mesmo confronto — ver
`ChampionshipDrawService.generateKnockout`) entram no mesmo embaralhamento
aleatório dos times, sem posição especial. Partida de chaveamento tem
`requires_winner = true` — vira propriedade da própria partida na criação,
então `MatchService.finish()` não precisa saber se é campeonato/mata-mata,
só olha esse campo pra exigir `winnerTeamId` quando o placar empata.

**Avanço de rodada é assíncrono por evento, não chamada direta** —
`MatchService.finish()` publica `MatchFinishedEvent` (não sabe nada de
chaveamento); `ChampionshipBracketListener` escuta e chama
`ChampionshipDrawService.advanceFromMatch`. Isso mantém `MatchService`
genérico, mas custou uma pegadinha real de `@TransactionalEventListener`
(ver próximo item).

**`advanceFromMatch` precisa de `@Transactional(propagation = REQUIRES_NEW)`,
não o padrão.** Bug real, difícil de achar: com propagação `REQUIRED`
(padrão), a escrita da próxima rodada nunca ia pro banco — sem exceção
nenhuma, o código executava do início ao fim, `save()` devolvia a entidade
com os valores certos, `TransactionSynchronizationManager.isActualTransactionActive()`
até dizia `true`, mas o Postgres nunca via a alteração. O motivo: dentro de
um listener `@TransactionalEventListener(phase = AFTER_COMMIT)`, o Spring
ainda enxerga a transação original (já commitada) como "ativa" por uma
janela curta — com `REQUIRED`, o método tenta aproveitar essa transação
já-finalizada em vez de abrir uma nova, e a escrita fica órfã. `REQUIRES_NEW`
força conexão/transação próprias sempre. Se outro listener parecido for
escrito no futuro, lembrar disso primeiro.

**Grupos + mata-mata (`format = GROUP_KNOCKOUT`) reaproveita as duas
engrenagens já existentes**, sem duplicar lógica: `playRoundRobin` (extraído
de `generateLeague`) roda a mini-liga de cada grupo, e `buildBracket`
(extraído de `generateKnockout`) monta a fase final. A única diferença do
`buildBracket` entre os dois formatos é a ordem da lista de times de
entrada — mata-mata puro passa embaralhada (`shuffle` aleatório), a fase
final pós-grupos passa já ranqueada pela classificação geral, sem
embaralhar de novo. Como o bye sempre cai na ponta que sobra do par
(posição `i` pareia com `bracketSize-1-i`), manter a ordem ranqueada faz o
bye cair sozinho pro melhor colocado — seeding padrão de graça, sem lógica
extra.

**Tamanho de grupo tem que ser par, sempre** — decisão de produto, não só
detalhe técnico: deixa o terreno pronto pra uma fatia futura de séries
ouro/prata/bronze (quem não classifica dos grupos joga entre si), que
precisaria dividir cada grupo em metades iguais. `POST .../draw` valida:
número de equipes divisível pelo `groupCount` **e** o tamanho de grupo
resultante par — senão `422 INVALID_GROUP_COUNT` ou `422
GROUP_SIZE_MUST_BE_EVEN`. Bônus: grupo com tamanho par nunca tem bye
fictício dentro do grupo (`playRoundRobin` só usa bye pra número ímpar).

**Classificação geral pós-grupos = junta os classificados de todos os
grupos numa lista só e reordena** (pontos → saldo de gols → gols marcados →
`drawOrder`), não segrega por "todos os 1ºs colocados primeiro". O
`drawOrder` é a posição de cada time no embaralhamento original do sorteio
(mesmo que decide os grupos) — funciona como desempate final estável, sem
precisar de confronto direto.

**Início do mata-mata pós-grupos pode ser automático ou manual, por
campeonato** (`autoStartKnockoutPhase`, decidido na criação). Automático
usa o mesmo padrão de evento do avanço de rodada: `ChampionshipBracketListener`
chama `ChampionshipDrawService.maybeStartKnockoutPhase` a cada partida de
grupo que termina — método idempotente e silencioso (não faz nada se não
for `GROUP_KNOCKOUT`, se `autoStartKnockoutPhase` estiver desligado, ou se
ainda tiver partida de grupo pendente), então pode ser chamado por
qualquer partida sem se preocupar em saber se foi "a última". Precisa do
mesmo `@Transactional(propagation = REQUIRES_NEW)` do `advanceFromMatch` e
pelo mesmo motivo (chamado de dentro de `AFTER_COMMIT`). O endpoint manual
(`POST .../draw-knockout`) fica disponível nos dois modos — é inofensivo
com o automático ligado, por causa da guarda de `409
KNOCKOUT_ALREADY_STARTED`.

**Data da fase final pós-grupos continua a contagem de `roundIntervalDays`
de onde a fase de grupos parou**, em vez de reiniciar do `drawStartDate`.
Isso exigiu gravar `knockoutRoundOffset` no campeonato (quantas rodadas de
grupo já foram usadas) porque o avanço de rodada mais profundo do
mata-mata (`advance`, chamado pelo listener, potencialmente dias depois)
não tem outro jeito de saber esse deslocamento. Bug real encontrado
testando: a fórmula original somava o offset em rodadas direto aos dias
(`roundOffsetBase + (toRound - 1) * interval`) em vez de multiplicar o
total pelo intervalo (`(roundOffsetBase + toRound - 1) * interval`) —
compilava e passava nos testes unitários, só apareceu com uma partida real
de fase final gerada dias "depois" dos grupos.

**Notificação push é stub (`PushSender`/`LoggingPushSender`), mesmo padrão
do `EmailSender`** — só loga, não manda nada de verdade. Trocar por Firebase
Admin SDK de verdade é implementar a interface e trocar o bean, zero mudança
em quem chama. `notification_type` é `TEXT` livre no banco (não
`CREATE TYPE ... ENUM` como os outros enums do projeto) — o `NotificationType`
é só um enum Kotlin comum (`@Enumerated(EnumType.STRING)`, sem
`@JdbcTypeCode(SqlTypes.NAMED_ENUM)`), então adicionar um tipo novo no
futuro não pede migration.

**`NotificationService` lê repositório de outro módulo direto, não o
Service** — única exceção deliberada à convenção usual. Quem dispara
notificação é um listener de sistema (`AFTER_COMMIT`), não uma requisição
de usuário autenticado; os Services de time/campeonato fazem checagem de
ator (`requireStaff` etc.) que não faz sentido nesse contexto, então ler
repositório (só leitura) direto evita simular um "ator" que não existe.

**5 eventos disparam push, cada um com `@Transactional(propagation =
REQUIRES_NEW, readOnly = true)`** no método que resolve destinatário e
envia — mesmo motivo já documentado pro `advanceFromMatch`/
`maybeStartKnockoutPhase`: chamado de dentro de `AFTER_COMMIT`, onde
reaproveitar a transação original é terreno minado mesmo só pra leitura.
Ausência de linha em `notification_preferences` = notificação habilitada
por padrão (evita semear uma linha por usuário x tipo).

**`device` já existia sem efeito desde o primeiro commit** — o campo em
`RegisterRequest`/`LoginRequest`/`GoogleAuthRequest` nunca foi lido. Agora
`AuthService.buildAuthResponse` registra o device (upsert por `fcmToken` —
se o token já pertencia a outro usuário, reatribui) quando `fcmToken` e
`platform` vêm preenchidos.

**Apelido é único na plataforma (`uq_users_nickname_lower`, mesma técnica
do `lower(email)` da V4) e só pode ser definido uma vez** — decisão de
produto: tentar de novo dá `409 NICKNAME_ALREADY_SET`. Trocar mais de uma
vez fica pra uma fatia paga futura. `effectiveName` (`nickname ?: displayName`)
substitui o nome de exibição nos 3 lugares que mostram alguém pros outros
(`TeamMemberDto`, `MatchParticipantDto`, `ChampionshipStaffDto`) — troca de
valor, não de forma, nenhum DTO ganhou campo novo. No próprio perfil
(`UserProfileDto`) os dois campos continuam expostos crus, sem resolução.

**Busca de pessoas (`GET /users/search`) só retorna perfil `PUBLIC`** —
mesma regra de privacidade já usada em `TeamService.detail`, mas sem o
conceito de "insider" (busca global não tem time/campeonato de contexto).
Substring case-insensitive em apelido **e** nome de exibição, com `%`/`_`
escapados antes de bindar no `LIKE` (senão vira wildcard sem o usuário
querer). Sem paginação de verdade — limite fixo de 20 resultados.

**Estatísticas novas pesquisadas** (V10): futebol ganhou `SAVES`/`GOALS_CONCEDED`
(faltava tudo de goleiro); vôlei ganhou `KILLS`/`DIGS`/`ASSISTS` (mais
centrais que só "pontos" — qualquer planilha de vôlei quebra por
fundamento). `match_player_stats` ganhou `team_id` (tabela nunca tinha
linha nenhuma até essa fatia, então `NOT NULL` direto sem backfill) —
evita ter que redescobrir o time via `match_participants` toda vez que
monta um ranking.

**`StatsService`/`ProfileService` leem repositório de outro módulo direto,
não o Service** — mesma exceção deliberada já usada pelo `NotificationService`:
`StatsService` seria o análogo do `VotingService` (injeta `MatchRepository`/
`MatchParticipantRepository`/`TeamMemberRepository` direto, sem depender
do `MatchService`); `ProfileService` é puro ponto de agregação (lê de
`auth`, `voting`, `stats`, `championship` e `team` ao mesmo tempo), sem
ator autorizado por trás pra justificar passar pelo Service de cada um.

**`StandingsCalculator` é um objeto puro, sem Spring** — criado porque
`ChampionshipService` (agora calcula colocação final da liga pro
`finish()`) não pode injetar `ChampionshipDrawService` de volta pra
reusar o cálculo de tabela: `ChampionshipDrawService` já injeta
`ChampionshipService` (pro `requireStaff`), então a dependência inversa
seria circular. Um objeto sem dependência nenhuma resolve sem mexer em
quem depende de quem.

**Disputa de 3º lugar (`thirdPlaceMatch`, escolhida na criação do
campeonato) reusa a mesma peça do chaveamento** — uma
`ChampionshipBracketEntry` extra em `(round = totalRounds, position = 1)`,
ao lado da final (`position = 0`). Se a comissão não ligou a opção, essa
entrada nunca existe e o resto do mecanismo (`advance()` tentando achar
`(toRound, 1)`) vira no-op sozinho — não tem `if (thirdPlaceMatch)`
espalhado pelo código. Sem a opção ligada, os dois perdedores de
semifinal dividem o 3º lugar (mesmo em `team_achievements`), como já
era antes dessa fatia.

**Conquista de time (`team_achievements`) e prêmio (`championship_awards`)
nunca são criados por usuário** — a primeira é calculada sozinha em
`ChampionshipService.finish()` (best-effort: se a final não foi jogada
ainda, só não grava nada, o `finish()` não falha por causa disso); a
segunda exige `championship.status == FINISHED` e que o vencedor esteja
de fato inscrito no elenco daquele time nesse campeonato — sem isso, dá
pra premiar qualquer `userId` em qualquer campeonato, mesmo sem relação
nenhuma.

**5 lacunas de backend achadas construindo a Fase 2 do app (vertical
time/atleta)** — nenhuma exigiu migration, todas aditivas sobre schema já
existente:
- `GET /sports` e `GET /age-categories` nunca existiram como rota pública
  (só uso interno via `findByCodeAndIsActiveTrue`) — sem eles a tela de
  criar time não tinha como popular os pickers.
- `MatchDto` não expunha `finishedAt`/`votingStatus`/`votingClosesAt`
  mesmo esses campos existindo na entidade desde sempre — sem isso a tela
  de votação não tinha como montar o countdown nem saber se a janela já
  fechou.
- Não existia como resolver token de convite → time antes de decidir
  entrar. `GET /team-invites/{token}/preview` reusa o hash+lookup do
  `join()` só que sem o `PESSIMISTIC_WRITE` (é leitura, não consome o
  convite) — token no path, igual o próprio link de convite já funciona
  (a regra "nunca token na URL" vale pro `POST /join`, não pro link).
- `CreateInviteRequest.requiresApproval` já default `true` desde a fatia
  de times, mas **nunca existiu endpoint pra listar nem aprovar
  pendentes** — todo convite com aprovação obrigatória deixava o atleta
  `PENDING` pra sempre. `GET .../members/pending` +
  `POST .../approve|reject` fecham esse ciclo.
- **Sem endpoint de busca/descoberta de time de terceiros** — criar
  partida contra um time cadastrado (`awayTeamId`) não tem como buscar o
  `id` do adversário. Decisão: a tela de criar partida usa só
  `awayTeamName` (adversário avulso) por enquanto; desafiar time
  cadastrado fica pra fatia futura junto de um endpoint de descoberta.

**Limite de 3 times como comissão técnica por pessoa (`app.rules.max-teams-as-coach`),
contando o próprio time criado.** Regra de negócio pedida pelo usuário depois
de ver o protótipo: todo mundo pode ser atleta e técnico ao mesmo tempo (nos
dois papéis globais, `isCoach`/`isAthlete`), mas uma pessoa só pode estar na
comissão técnica (`HEAD_COACH` ou `ASSISTANT_COACH`) de até 3 times no total.
Antes desta fatia, convite sempre concedia `ATHLETE` — agora
`CreateInviteRequest.roleGranted` deixa escolher `ASSISTANT_COACH` também
(nunca `HEAD_COACH`, que só existe por criação de time). O limite é checado em
`TeamService.requireCoachSlotAvailable` — chamado tanto em `InviteService.join`
(convite sem aprovação, vira `ACTIVE` na hora) quanto em
`TeamService.approveMember` (convite com aprovação, vira `ACTIVE` só quando o
técnico aprova) — nos dois pontos onde a associação realmente passa a valer,
não na criação do convite ou no `PENDING`. `join()` também passou a exigir
`user.isCoach` (não `isAthlete`) quando o convite concede comissão técnica —
antes disso, um convite de comissão exigia erroneamente que a pessoa tivesse
marcado "atleta" no onboarding.

**`gender` do `User` já existia desde a Fase 0 do onboarding
(`OnboardingRequest.gender`) mas nunca era devolvido em DTO nenhum e o app
nunca perguntava.** Exposto agora em `UserProfileDto`, `TeamMemberDto` e
`MatchParticipantDto` (naipe do atleta no elenco/escalação) — nenhuma
migration, o campo e a coluna já existiam, só a resposta HTTP mudou.

**2 lacunas de backend achadas construindo a Fase 3 do app (vertical
campeonato)** — bem menos que a Fase 2 porque a maior parte do backend de
campeonato (grupos, mata-mata, disputa de 3º lugar, estatística, prêmios,
conquistas, perfil) já tinha sido implementada numa fatia anterior, sem
frontend nenhum ainda consumindo. Nenhuma das duas lacunas exigiu migration:
- `GET /championships/{id}/standings` só existia pra `GROUP_KNOCKOUT`
  (`422 NOT_A_GROUP_KNOCKOUT_CHAMPIONSHIP` pra qualquer outro formato) —
  a lógica de cálculo (`StandingsCalculator.compute`) já era genérica, só
  nunca tinha sido exposta por HTTP pra liga. `ChampionshipDrawService.groupStandings`
  agora trata `LEAGUE` como um grupo implícito (todo time `ACCEPTED` com
  `groupIndex == null`, partidas com `groupIndex == null`), devolvendo o
  mesmo `List<GroupStandingsDto>` com 1 elemento (`groupIndex = 0`, sem
  grupo de verdade). Só `KNOCKOUT` puro continua sem classificação
  (`422 NO_STANDINGS_FOR_FORMAT` — renomeado, o código antigo não fazia
  mais sentido cobrindo só um caso).
- **Sem busca de time pra convidar pra campeonato** — mesma lacuna que a
  Fase 2 já tinha identificado e adiado (usuário confirmou no feedback
  pós-demo que ficaria pra Fase 3). `GET /teams/search?q=&sportCode=`
  espelha exatamente `AuthService.searchUsers`/`UserRepository.search`
  (`QUERY_TOO_SHORT` com menos de 2 chars, escape de `%`/`_` antes do
  `LIKE`, top 20, sem paginação de verdade) — só sem visibilidade a
  filtrar (time não tem `profileVisibility` como usuário), e com
  `sportCode` como filtro opcional (facilita achar time compatível, já
  que `inviteTeam` rejeita `SPORT_MISMATCH` de qualquer forma).

## Próximas fatias

> **Foco atual: app mobile (React Native + Expo).** Fases 0, 1, 2 e 3 estão
> prontas — ver `docs/FRONTEND_PLAN.md`. Fase 3 entregou a vertical
> campeonato ponta a ponta (criar → convidar/criar time avulso → inscrever
> elenco → iniciar → sortear → chaveamento/classificação/leaderboards →
> registrar estatística → finalizar → conquistas e prêmios automáticos no
> time e no perfil), verificada contra a API local (curl pro fluxo em
> massa + browser pras telas novas). Só falta o polimento de demo (Fase 4)
> — não deve gerar fatia de backend, exceto o que estiver listado abaixo
> como P1/P2 do plano.

Ainda pendentes do plano de front-end (P1/P2, nenhum bloqueante):
paginação nas listas de partidas/leaderboard, filtrar leaderboard vazio no
servidor, N+1 em `ProfileService.achievementsFor`, upload de imagem
(protótipo usa avatar por iniciais), rate limit em `/auth/*`,
`X-Request-Id` correlacionando log e resposta, e `TOKEN_EXPIRED` distinto
de `UNAUTHENTICATED` (hoje o cliente não sabe se deve tentar refresh ou
deslogar).

1. **Esportes de dupla (beach tennis, futevôlei) — fatia própria, pós-MVP.**
   Uma dupla pode ou não estar vinculada a um time; o que sempre aparece é o
   nome da dupla (`Arena Goiás: Zé e Luís`, ou só o nome da dupla). Convite
   pra campeonato muda de fluxo aqui: se quem é convidado é um **time**, a
   comissão só seleciona quais atletas participam (igual ao fluxo atual);
   se quem é convidado é um **atleta avulso**, só nesse caso ele pode convidar
   outro atleta pra formar dupla com ele — o apelido funciona como
   identificador pra mandar esse convite.
2. **Repescagem no mata-mata e séries ouro/prata/bronze** pra quem não
   classifica dos grupos — comum em campeonato amador de vôlei/futebol.
   Terreno já preparado (`GROUP_KNOCKOUT` exige tamanho de grupo par, então
   sempre dá pra dividir metade/metade), mas o desenho do fluxo em si ainda
   não foi feito.
3. **Convite direto de time pro atleta**, com limite de 3 times por atleta
   — mais times fica pra um upgrade pago futuro. Mencionado pelo usuário
   como parte da tese de negócio: estatística/histórico de carreira (já
   entregue nesta fatia) é o que dá valor pro atleta amador acumular
   trajeto num único app, e o convite direto é o que traz esse atleta pra
   dentro contando com esse histórico.
4. **Revogar time já convidado/aceito de um campeonato** —
   `ChampionshipTeamStatus.REVOKED` existe no enum mas nenhum código o usa
   ainda; hoje só o time convidado pode recusar (`respond`), a comissão do
   campeonato não tem como remover.
5. **Catálogo de posições por esporte** (`GET /sports/{code}/positions`) —
   `positionCode` já é aceito e validado em endpoints que criam
   participante/jogador, mas não existe rota pra listar as opções; a UI
   deixa o campo opcional/omitido desde a Fase 2.

Próxima migration livre é V11 (V3 login manual, V4 fix de `email`, V5
campeonatos, V6 partida de campeonato, V7 sorteio liga/mata-mata, V8
sorteio grupos + mata-mata, V9 apelido, V10 estatísticas/prêmios/conquistas).

## Front-End Future Implementations

Coisas que dá pra resolver só no client, sem mudar o backend — ficam
anotadas aqui em vez de virar fatia própria, a não ser que a gente descubra
que precisa mesmo de suporte no servidor.

- **Regra de votação de campeonato** (atleta vota mas fica "interno" — some
  no histórico da partida, não entra na média oficial; só adm/moderador do
  campeonato + técnico contam pra média oficial). Hoje o backend já expõe
  `voterRole`/pesos por voto; a ideia é o client decidir o que é "oficial"
  pra exibir em partida de campeonato, sem precisar de uma regra nova em
  `RatingCalculator`. Se na prática isso não der pra resolver só na UI
  (ex: precisar filtrar o cálculo, não só a exibição), volta a virar fatia
  de backend.
