# sportsapp-api — guia pra retomar o trabalho

Backend de um app de gerenciamento de times esportivos (o "produto principal"
é campeonato — futebol e vôlei no MVP, depois vôlei de praia e esportes de
dupla como beach tennis/futevôlei). Kotlin + Spring Boot 3 + Postgres.

**Leia [README.md](README.md) primeiro.** Ele é o mapa de decisões do
projeto — endpoints, regras de negócio não óbvias, bugs reais já encontrados
e corrigidos, e "Próximas fatias" com a fila priorizada. Este arquivo aqui é
só operacional: como construir/testar e como a gente tem trabalhado.

> **Frente atual: app mobile.** O backend está na Fase 0 concluída do
> [docs/FRONTEND_PLAN.md](docs/FRONTEND_PLAN.md) — leia esse documento antes
> de mexer no app. Ele é auto-suficiente: inventário de endpoints, armadilhas
> do backend que o cliente precisa respeitar (a do refresh é a mais séria),
> arquitetura, rotas e tarefas por fase.

## Ambiente local: sem JDK 21 instalado

O projeto exige `sourceCompatibility = 21` mas esta máquina não tem JDK 21
(só 17/19). **Sempre compilar/testar via Docker**, mesma imagem do
`Dockerfile`:

```bash
# compilar
MSYS_NO_PATHCONV=1 docker run --rm -v "/d/sportsapp-api:/app" -w /app \
  gradle:8.10-jdk21 gradle compileKotlin compileTestKotlin --console=plain --no-daemon

# testes
MSYS_NO_PATHCONV=1 docker run --rm -v "/d/sportsapp-api:/app" -w /app \
  gradle:8.10-jdk21 gradle test --console=plain --no-daemon
```

`MSYS_NO_PATHCONV=1` é necessário no Git Bash/Windows pra `-v`/`-w` não
serem "corrigidos" incorretamente.

## Verificação de ponta a ponta (não pular)

Compilar e testes unitários não bastam — vários bugs reais só apareceram
testando contra Postgres de verdade (ver README, seção de decisões: o bug do
`CITEXT`, o do `@TransactionalEventListener` com `REQUIRES_NEW`). Fluxo
padrão usado em toda fatia nova:

```bash
# banco (uma vez, fica rodando)
docker compose up -d db

# subir a API real num container na mesma rede docker
MSYS_NO_PATHCONV=1 docker run -d --name sportsapp-api-verify \
  --network sportsapp-api_default \
  -v "/d/sportsapp-api:/app" -w /app \
  -e DB_URL="jdbc:postgresql://db:5432/sportsapp" \
  -e DB_USER=sportsapp -e DB_PASSWORD=sportsapp \
  -e GOOGLE_CLIENT_IDS="test-client-id" \
  -e JWT_SECRET="0123456789012345678901234567890123456789" \
  -p 18080:8080 \
  gradle:8.10-jdk21 gradle bootRun --console=plain --no-daemon

# esperar "Started SportsAppApplicationKt" no log, depois testar via curl
docker logs sportsapp-api-verify 2>&1 | grep -E "Started SportsAppApplicationKt|FAILED"

# limpar ao final
docker rm -f sportsapp-api-verify
```

Sempre **parar o container `-verify` antes de rodar `gradle` de novo** (ele
prende o lock do `.gradle/` compartilhado no volume montado).

Access token dura 15 min (`app.jwt.access-token-ttl: PT15M`) — em sessões de
teste longas, relogar (`POST /auth/login`) em vez de reusar token velho.

Usuários de teste já existentes no banco de dev (senha `senha1234` em todos):
`adm.campeonato@example.com` (coach), `tecnico.b@example.com` (coach, dono
de "Time do Tecnico B"). Reaproveitar em vez de recriar quando fizer sentido.

## App mobile (`app/`) — NÃO usa Docker

O backend precisa de Docker por causa do JDK 21; o app não. Node já está
instalado (`v22.15.1`), roda direto:

```bash
cd app
npm install
npx expo start          # QR code -> Expo Go
npx expo start --web    # navegador (usa o CORS configurado na Fase 0)
npx tsc --noEmit        # checagem de tipos
```

O Gradle ignora `app/` — os dois projetos convivem no mesmo repo sem se
tocar. **Celular não alcança `localhost`**: aponte `EXPO_PUBLIC_API_URL` pro
IP LAN da máquina ou pra API deployada.

## Convenções do código (já estabelecidas, seguir sempre)

- **Um pacote por feature**: `auth`, `team`, `match`, `voting`,
  `championship`, cada um com `domain/`, `dto/`, `XRepositories.kt`,
  `XService.kt`, `XController.kt`.
- **Entidades JPA são classes finas** (`var` + valor default), enums Kotlin
  mapeados com `@Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)`
  batendo com `CREATE TYPE ... AS ENUM` do Postgres.
- **Erros de negócio** via `com.sportsapp.common.Errors` (`notFound`,
  `forbidden`, `conflict`, `unprocessable`, `unauthorized`) — nunca lançar
  exceção genérica. Código de erro estável em `SCREAMING_SNAKE_CASE`, nunca
  a mensagem (cliente ramifica pelo `code`, não pelo texto).
- **Privacidade aplicada na montagem da resposta**, nunca escondida só na UI
  — ver `TeamService.detail`/`MatchService.detail` pro padrão.
- **Reaproveitar serviço de outro módulo por injeção direta** (ex:
  `ChampionshipService` injeta `TeamService`/`MatchService`), não duplicar
  lógica. Quando o módulo "de baixo" (ex: `match`) precisa reagir a algo de
  um módulo "de cima" (ex: `championship`) sem conhecê-lo, usar evento do
  Spring (`ApplicationEventPublisher` + `@TransactionalEventListener`) — ver
  `MatchFinishedEvent`. **Se escrever outro listener assim, lembrar do
  `REQUIRES_NEW`** (documentado no README).
- **Migration nova a cada fatia**, nunca editar uma já commitada. Próximo
  número livre está anotado no fim do README.
- Sem testes de integração com banco (não tem Testcontainers configurado
  ainda) — a verificação real é o fluxo manual via Docker acima.

## Como a gente trabalha

1. Fatia por vez, seguindo a fila de "Próximas fatias" do README (ou o que
   o usuário pedir na hora).
2. Fatia grande o suficiente pra ter decisão de design → `EnterPlanMode`,
   escrever o plano (contexto, migration, arquivos, fora de escopo,
   verificação), `ExitPlanMode` pra aprovação antes de codar.
3. Implementar → compilar/testar via Docker → subir API real e testar o
   fluxo via curl (não só o caminho feliz, os guards de erro também) →
   atualizar o README (endpoints, decisões, próximas fatias) → só então
   perguntar sobre commit.
4. **Só commitar/dar push quando o usuário pedir explicitamente.** Depois do
   primeiro push (remote `https://github.com/Gabrielmota7/SportsManagement.git`,
   branch `master`), a credencial já fica salva — não precisa pedir pro
   usuário autenticar de novo.
5. Mensagem de commit em português, sem emoji, terminando com
   `Co-Authored-By: Claude Sonnet 5 <noreply@anthropic.com>`.
