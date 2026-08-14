# Plano do app mobile (React Native + Expo)

Documento de execução. Foi escrito pra ser auto-suficiente: quem pegar isto
não precisa reanalisar o backend pra começar. Complementa o
[README.md](../README.md) (decisões de negócio) e o
[CLAUDE.md](../CLAUDE.md) (como construir/testar).

## Estado

| Fase | O que é | Status |
|---|---|---|
| **0** | Backend: rotas `/users/me/*`, fix da escalação, CORS, health check | ✅ **feito** (commit `15ac425`) |
| **1** | Esqueleto do app: Expo + Router + HTTP + auth/onboarding | ✅ **feito** |
| **2** | Vertical time/atleta: time → convite → partida → escalação → finalizar → votação → perfil | ✅ **feito** |
| **3** | Vertical campeonato: criar → times → sorteio → chaveamento/classificação → estatística → premiação | ✅ **feito** |
| **4** | Polimento de demo: estados vazios, skeletons, push, seed | ⬜ |

Objetivo: protótipo apresentável ao cliente cobrindo **as duas verticais**.

## Decisões travadas

- **React Native + Expo**, TypeScript `strict`. Máquina de dev é Windows →
  build iOS local é impossível em qualquer stack; EAS Build resolve na nuvem.
- **API deployada em nuvem** pra demo (o cliente testa no próprio celular).
- **Sem upload de imagem no protótipo.** `logoUrl`/`photoUrl` existem como
  `TEXT` mas não há endpoint de upload. O app usa **avatar/escudo por
  iniciais + cor derivada do id** — fica bom na demo e adia o storage.
- **O app vive em `app/` neste mesmo repo** (monorepo). Os tipos do app
  espelham os DTOs do backend; história única faz o drift aparecer no diff.
  O Gradle não enxerga `app/`.

## Ambiente (diferente do backend — não precisa de Docker)

Node já instalado (`v22.15.1`). O app roda direto, sem container:

```bash
cd app
npm install
npx expo start          # QR code -> Expo Go no celular
npx expo start --web    # navegador (precisa do CORS que a Fase 0 configurou)
```

Backend local pra desenvolver contra: `docker compose up -d db` + o
container `bootRun` do CLAUDE.md. **Celular não alcança `localhost`** — use
o IP LAN da máquina (`EXPO_PUBLIC_API_URL=http://192.168.x.x:18080`) ou a
API já deployada.

---

## Inventário de endpoints

Base: `/api/v1`. Tudo `Bearer` exceto onde marcado. Erros são RFC 7807
(`ProblemDetail`) com `code` estável — **ramifique sempre por `code`, nunca
pela mensagem**.

### Auth / usuário
| Método | Rota | Nota |
|---|---|---|
| POST | `/auth/register` · `/auth/login` · `/auth/google` | públicos. Devolvem `AuthResponse { accessToken, refreshToken, expiresIn, user }`. Aceitam `device { fcmToken, platform, label }` opcional |
| POST | `/auth/refresh` | público. Rotaciona. **Ver armadilha abaixo** |
| POST | `/auth/logout` | revoga todas as sessões |
| POST | `/auth/password-reset/request` · `/confirm` | públicos; request é sempre 204 |
| POST | `/auth/email/verify` | público |
| POST | `/users/me/email/resend-verification` | 409 se já verificado |
| GET | `/users/me` | **primeira chamada do app**; decide qual tela mostrar |
| POST | `/users/me/onboarding` | papel + `birthDate` (gate 16 anos) + visibilidade |
| PUT | `/users/me/nickname` | **irreversível** — 409 se já definido |
| GET | `/users/search?q=` | ≥2 chars, só perfis `PUBLIC`, máx 20 |

### Times
| Método | Rota | Nota |
|---|---|---|
| GET | `/users/me/teams` | aba Meus times; exclui temporários; traz `role` + `memberCount` |
| POST | `/teams` | 409 `PLAN_LIMIT_REACHED` (limite 1 no plano free) |
| GET | `/teams/{id}` | membros filtrados por privacidade; `viewerRole` |
| POST | `/teams/{id}/invite-link` | devolve `url` + `deepLink` (token só aqui, 1x). `roleGranted`: ATHLETE ou ASSISTANT_COACH, nunca HEAD_COACH |
| GET | `/team-invites/{token}/preview` | resolve token → time sem consumir; token no path (igual o link); traz `roleGranted` |
| POST | `/teams/{id}/join` | **token no BODY**, nunca na URL. 409 `COACH_LIMIT_REACHED` se convite de comissão e pessoa já é técnico em 3 times |
| GET | `/teams/{id}/members/pending` · POST `.../approve` · `.../reject` | fila de aprovação, staff-only, 409 se não pendente |
| GET | `/teams/{id}/achievements` | colocações, só o sistema grava |
| GET | `/teams/{id}/championship-invites` | convites pendentes do time |
| GET | `/teams/search?q=&sportCode=` | busca time de terceiros pra convidar pra campeonato; `sportCode` filtra opcional |

### Partidas
| Método | Rota | Nota |
|---|---|---|
| GET | `/users/me/matches?from=&to=` | **agenda unificada**, ordem ascendente. Default: −7d a +90d |
| POST | `/teams/{id}/matches` | equipe da URL é mandante; adversário cadastrado **ou** avulso |
| GET | `/teams/{id}/matches` | ordem descendente |
| GET | `/matches/{id}` | `participants` null se você não é membro ativo |
| PUT | `/matches/{id}/lineup` | lista inteira; só `SCHEDULED` |
| POST | `/matches/{id}/finish` | placar; abre a votação sozinha. `MatchDto` traz `finishedAt`/`votingStatus`/`votingClosesAt` |
| PUT/GET | `/matches/{id}/stats` | só depois de `FINISHED` |
| POST | `/matches/{id}/votes` · GET `/ratings` | janela + quórum, ver abaixo |

### Campeonatos
| Método | Rota | Nota |
|---|---|---|
| GET | `/users/me/championships` | traz `relation`: ADMIN·MODERATOR·TEAM_STAFF·PLAYER |
| POST | `/championships` | exige `isCoach`; `format` LEAGUE·KNOCKOUT·GROUP_KNOCKOUT |
| GET | `/championships/{id}` | comissão + times + contagem de inscritos |
| POST | `/championships/{id}/start` · `/finish` | máquina de estados, ver abaixo |
| POST/DELETE | `/championships/{id}/moderators[/{userId}]` | só ADMIN, limite 8 |
| POST | `/championships/{id}/teams/invite` · `/teams/{teamId}/respond` | |
| POST | `/championships/{id}/temporary-teams` | cria time avulso E inscreve o elenco |
| PUT | `/championships/{id}/teams/{teamId}/roster` | só time real, dentro do min/max |
| POST/GET | `/championships/{id}/matches` | |
| POST | `/championships/{id}/draw` | **1x só**; GROUP_KNOCKOUT exige `groupCount`+`qualifiersPerGroup` |
| POST | `/championships/{id}/draw-knockout` | fase final pós-grupos (manual) |
| GET | `/championships/{id}/bracket` | `format = KNOCKOUT` ou `GROUP_KNOCKOUT`; `entries` tem 2 na última rodada se `thirdPlaceMatch=true` (posição 0 = final, 1 = 3º lugar) |
| GET | `/championships/{id}/standings` | `LEAGUE` (1 tabela) e `GROUP_KNOCKOUT` (1 por grupo); `KNOCKOUT` puro não tem |
| GET | `/championships/{id}/leaderboards` | top 10 por estatística rankeável, sem paginação |
| POST/GET | `/championships/{id}/awards` | só depois de `FINISHED` |

### Outros
`GET /sports` · `GET /age-categories` · `GET /sports/{code}/stat-definitions` ·
`GET /users/{id}/profile` · `POST|DELETE /users/me/devices` ·
`GET|PUT /users/me/notification-preferences`

---

## Armadilhas do backend que o app precisa respeitar

### 1. Refresh single-flight — o item mais crítico do app

`/auth/refresh` **rotaciona** o token e revoga **todas** as sessões se um
token já rotacionado for reapresentado (`REFRESH_TOKEN_REUSED`) — proteção
correta contra roubo. Mas o access token dura **15 min** e a Home dispara
várias queries juntas: sem proteção, N requests expiram, N refreshes
disparam, o segundo apresenta um token morto e **o usuário é deslogado de
todos os dispositivos**.

```ts
// lib/http/refresh.ts — obrigatório
let inFlight: Promise<string> | null = null;

export function refreshAccessToken(): Promise<string> {
  if (!inFlight) {
    inFlight = doRefresh().finally(() => { inFlight = null; });
  }
  return inFlight;           // todos os chamadores aguardam a MESMA promise
}
```

O interceptor: em 401 → `await refreshAccessToken()` → replay da request
original **uma vez**. Se o refresh falhar → logout limpo. Nunca dois
refreshes em paralelo.

### 2. Ordem obrigatória do campeonato

`REGISTRATION → start() → draw() → (partidas) → finish()`. Convite/elenco só
em `REGISTRATION`; sorteio só em `IN_PROGRESS` e **uma vez só**; premiação só
depois de `FINISHED`. A UI precisa guiar essa ordem — ninguém adivinha.

### 3. Votação tem janela e quórum

`finish()` abre a votação sozinha e ela fecha por job (`voting-window-hours:
72`). Sem countdown visível o atleta perde o prazo. E a média volta `null`
até **4 votos** (`peer-vote-quorum`) — mostrar "faltam 2 votos" em vez de
uma tela vazia que parece quebrada.

### 4. Apelido é definido uma vez só

`409 NICKNAME_ALREADY_SET`. Confirmação dupla na UI, não um input comum.
Formato: `^[a-zA-Z0-9_.]+$`, 3–24.

### 5. Escalação manda a lista inteira

`PUT .../lineup` substitui tudo. Ausência exige motivo
(`ABSENCE_REASON_REQUIRED`) e presença **não** pode ter motivo. Em partida de
campeonato só quem está no elenco inscrito pode ser escalado
(`NOT_IN_CHAMPIONSHIP_ROSTER`).

### 6. Placar e estatística são duas chamadas

`/stats` exige `FINISHED`. Se a segunda falhar, a partida fica finalizada sem
estatística → precisa de fila com retry, não de um alerta de erro.

### 7. Time temporário não é time do usuário

Não aparece em `/users/me/teams` (mas aparece na agenda). Não pode ser
convidado pra campeonato (`CANNOT_INVITE_TEMPORARY_TEAM`) e tem elenco fixo
(`TEMPORARY_TEAM_ROSTER_FIXED`).

---

## Arquitetura do app

| Camada | Escolha |
|---|---|
| Rotas | **Expo Router** (file-based; deep link nativo pro convite) |
| Server state | **TanStack Query v5** — cache, retry, optimistic, fila offline |
| Client state | **Zustand**, só sessão + UI. Estado de servidor **não** vai pra store |
| Forms | React Hook Form + **Zod** espelhando as constraints do backend |
| Storage | **expo-secure-store** — refresh token no Keychain/Keystore; access só em memória |
| Push | expo-notifications (backend já modela `devices`) |
| Erros | Sentry |

```
app/
  src/
    app/                    # rotas (Expo Router)
    features/               # espelha os pacotes do backend
      auth/ team/ match/ championship/ stats/ profile/ notification/
        api.ts              # ÚNICO ponto que fala com a rede
        queries.ts          # hooks TanStack + queryKeys
        types.ts            # DTOs espelhando o backend
        components/
    lib/
      http/                 # cliente, interceptor, refresh single-flight
      errors/               # code -> mensagem PT-BR
      design/               # tokens, tema
    components/ui/
```

**Regra:** componente nunca chama `fetch`. Mesma intuição do backend ("um
pacote por feature") dos dois lados.

### Rotas

```
(auth)/        login · register · forgot-password · verify-email
(onboarding)/  role · birthdate · nickname
(app)/(tabs)/  index(Home) · teams · championships · profile
  team/[id]/         index · roster · matches · achievements · invite
  match/[id]/        index · lineup · finish · stats · votes · ratings
  championship/[id]/ index · teams · matches · bracket · standings ·
                     leaderboards · awards · draw
  user/[id]
```

---

## Mapa de erros (`code` → mensagem)

O backend tem ~90 códigos estáveis. Crie `lib/errors/messages.ts` com um
`Record<string, string>` e um fallback genérico. Os que mais aparecem na UX:

| code | Mensagem sugerida |
|---|---|
| `PLAN_LIMIT_REACHED` | "Seu plano permite 1 equipe." + CTA de upgrade (gancho do plano pago) |
| `NICKNAME_TAKEN` | "Esse apelido já está em uso." + sugerir variações |
| `NICKNAME_ALREADY_SET` | "Seu apelido já foi definido e não pode ser trocado." |
| `MINIMUM_AGE_NOT_MET` | "É preciso ter 16 anos ou mais." |
| `NOT_IN_CHAMPIONSHIP_ROSTER` | "Esse atleta não está inscrito no campeonato por esta equipe." |
| `VOTING_CLOSED` | "A janela de avaliação desta partida já fechou." |
| `NOT_ELIGIBLE_TO_VOTE` | "Você não pode avaliar este atleta." |
| `DRAW_ALREADY_DONE` | "O sorteio deste campeonato já foi feito." |
| `CHAMPIONSHIP_NOT_STARTED` | "Inicie o campeonato antes de sortear." |
| `GROUP_STAGE_NOT_FINISHED` | "Ainda há partidas da fase de grupos em aberto." |
| `INVITE_EXPIRED` / `INVITE_EXHAUSTED` / `INVITE_REVOKED` | "Este convite não é mais válido." |
| `REFRESH_TOKEN_REUSED` | "Sessão encerrada por segurança." + logout |
| `VALIDATION_FAILED` | usar o objeto `fields` pra marcar o input errado |

Lista completa: `grep -rhoE '"[A-Z][A-Z0-9_]{3,}"' src/main/kotlin`.

---

## Tarefas por fase

### Fase 1 — Esqueleto
1. `npx create-expo-app app --template` (TypeScript), Expo Router, TS strict.
2. `lib/design/`: tokens (cor, espaçamento, tipografia), tema claro/escuro.
3. `lib/http/`: cliente com base URL de env, `X-Request-Id`, interceptor 401,
   **refresh single-flight**, mapeamento de `ProblemDetail` → erro tipado.
4. `lib/errors/messages.ts`.
5. Sessão em Zustand + SecureStore; boot: tem refresh? → `/auth/refresh` →
   `/users/me` → decide rota (onboarding incompleto → `(onboarding)`).
6. Telas de auth + onboarding (papel, nascimento com gate de 16, apelido).
7. **Teste da armadilha:** invalidar o access token e abrir a Home; confirmar
   **um** refresh e sessão viva.

**Fase 1 feita e verificada contra a API real** (não só lida no código):
cadastro → onboarding (papel + nascimento, gate de 16 anos) → Home
disparando 3 queries autenticadas de uma vez (agenda, times, campeonatos) →
apelido com confirmação dupla → logout. O teste 7 foi reproduzido de
verdade: token de acesso corrompido em memória, as 3 queries da Home
invalidadas juntas, confirmado no `read_network_requests` que os 3 401
simultâneos disparam **exatamente um** `POST /auth/refresh`, seguido de 3
retries bem-sucedidos e sessão viva — não deslogou.

Achado nessa verificação: o `X-Request-Id` que o client manda em toda
chamada travava no CORS do backend (`allowedHeaders` só tinha
`Authorization`/`Content-Type`) — corrigido em `SecurityConfig.kt` (ver
README, seção de decisões). Sem isso, **nenhuma** chamada autenticada do
build web funcionava, incluindo o próprio `/auth/refresh`.

`expo-secure-store` não roda no build web (só Keychain/Keystore nativos) —
`lib/session/secureStore.ts` cai pra `localStorage` quando
`Platform.OS === "web"`, só pra destravar `expo start --web`; no app nativo
o caminho é o SecureStore de verdade.

Pra apontar o app (web ou simulador) pra API local em vez da nuvem, criar
`app/.env.local` com `EXPO_PUBLIC_API_URL=http://localhost:18080/api/v1`
(git-ignorado; `18080` é a porta do container `-verify` do CLAUDE.md).

### Fase 2 — Vertical time/atleta
Home (agenda + pendências) · Meus times · criar time · detalhe com elenco ·
gerar convite + compartilhar · entrar por deep link · criar partida ·
escalação (segmentado Titular/Banco/Ausente) · finalizar com placar ·
votação com countdown e quórum · perfil de carreira.

**Feita e verificada** com dois usuários reais (técnico + atleta) no browser
contra a API local — não só lida no código: cadastro → onboarding → criar
time (`team/create.tsx`, pickers de esporte/categoria via `features/catalog`
novo) → gerar convite (`team/[id]/invite.tsx`) → segundo usuário abre
`/invite/{token}` (mesma rota do deep link `sportsapp://invite/{token}`) →
preview do time → entra `PENDING` → técnico aprova pela fila em
`team/[id]/roster.tsx` → `useMyTeamsQuery` e `useTeamDetailQuery` invalidam
sozinhos, sem reload manual → cria partida avulsa
(`team/[id]/create-match.tsx`) → escala os três membros no controle
segmentado Titular/Banco/Ausente, testado o motivo obrigatório ao marcar
Ausente (`match/[id]/lineup.tsx`) → finaliza com placar
(`match/[id]/finish.tsx`) → Home destaca "Avalie a partida" sozinho porque
`votingStatus` virou `OPEN` → vota como técnico em `match/[id]/votes.tsx`,
confirma o countdown ("Faltam N dias") calculado de `votingClosesAt` e a
mensagem de quórum pendente.

A pesquisa (3 agentes Explore em paralelo lendo `team`/`match`/`voting`/
`profile`/`catalog` por completo) achou **5 lacunas reais de backend**
antes de codar — nenhuma pedia migration, todas resolvidas nesta mesma
fatia (ver README, seção de decisões, pra detalhe de cada uma):
`GET /sports`, `GET /age-categories`, `GET /team-invites/{token}/preview`,
a fila de aprovação (`GET .../members/pending` +
`POST .../approve|reject`), e os 3 campos que faltavam em `MatchDto`
(`finishedAt`, `votingStatus`, `votingClosesAt`) — sem eles a tela de
votação não tinha como montar o countdown.

**Fora de escopo, decisão registrada**: criar partida contra time
cadastrado (busca por `awayTeamId`) — não existe endpoint de
busca/descoberta de time de terceiros. A tela usa só `awayTeamName`
(adversário avulso) por enquanto. Abrir o deep link deslogado também fica
de fora — o guard da raiz manda pro login e o token se perde, não há
persistência do convite através do cadastro.

Componentes novos reutilizáveis (`components/ui`): `ChipSelect` (picker de
opção única — esporte/categoria/gênero na criação de time) e
`SegmentedControl` (Titular/Banco/Ausente na escalação), ambos usados por
padrões que já se repetiam 2-3 vezes antes de virar componente, não
antecipados.

**Rodada de feedback pós-demo (mesmo dia)** — usuário testou o protótipo e
pediu 4 ajustes, todos feitos e verificados (curl + browser, incluindo o
caso-limite exato do cap de técnico):
1. Atleta/comissão ausente não pode ser alvo de voto — já valia no backend;
   o que faltava era o front bloquear proativamente quando o **próprio
   avaliador** está ausente (`match/[id]/votes.tsx`). Comissão técnica NÃO é
   bloqueada pela própria ausência (vota como COACH, não como ATLETA — regra
   já existente em `VotingService.resolveVoterRoleAndWeight`, só documentada
   agora no front).
2. Placar da tela de finalizar usa "Sets" pra vôlei/vôlei de praia em vez de
   "Gols" (`features/match/labels.ts`, branch por `sportCode`).
3. Deep link agora atravessa cadastro/onboarding: o token é capturado do
   `Linking.getInitialURL()` antes do guard de auth descartar a rota, fica
   num store à parte (`lib/session/pendingInvite.ts`) e redireciona pro
   convite assim que a sessão fica pronta — não passa mais pela Home.
4. **Limite de 3 times como comissão técnica por pessoa** + convite agora
   escolhe o papel (atleta ou comissão) — ver README, seção de decisões, pro
   detalhe da regra e de onde o limite é checado.
5. **Naipe (gênero) exposto no elenco e na escalação** — `User.gender` já
   existia desde a Fase 0 mas nunca tinha UI nem DTO; agora tem etapa no
   onboarding (`(onboarding)/birthdate.tsx`, junto da data de nascimento) e
   aparece em `roster.tsx`/`lineup.tsx`.

Também confirmado que o botão voltar já funcionava (o "sumiço" relatado era
artefato de teste, navegação direta por URL reseta o histórico do browser) —
mesmo assim, fixado `headerBackVisible: true` explícito em todas as telas da
Fase 2 como reforço, já que o teste original foi feito no app nativo onde não
dava pra descartar 100% uma diferença de plataforma.

### Fase 3 — Vertical campeonato
Criar (com `format`, `thirdPlaceMatch`) · convidar time / criar time avulso ·
inscrever elenco · iniciar · sortear (form por formato) · chaveamento com
scroll horizontal por rodada · classificação · leaderboards · registrar
estatística · premiar · conquistas no time e no perfil.

**Feita e verificada.** Diferente da Fase 2, a maior parte do backend de
campeonato já existia de uma fatia anterior (grupos, mata-mata, disputa de
3º lugar, estatística, prêmios, conquistas, perfil) — a pesquisa achou só
**2 lacunas reais** (classificação de liga e busca de time, ver README,
seção de decisões), bem menos que as 5 da Fase 2.

Verificação combinou dois caminhos: **curl pra montar o cenário completo em
massa** (registrar 5 usuários, criar 4 times, criar campeonato
`GROUP_KNOCKOUT` com `thirdPlaceMatch=true`, convidar/aceitar os 4 times,
inscrever elenco, iniciar, sortear com `groupCount=2`/`qualifiersPerGroup=2`,
finalizar as 2 partidas de grupo, confirmar que a fase final — semifinais +
final + disputa de 3º — nasce sozinha via `autoStartKnockoutPhase`, finalizar
até a final, finalizar o campeonato e conferir `team_achievements`
calculado certo: 1º/2º/3º/sem colocação) — e **browser pras telas novas**,
logado como o atleta campeão contra essa mesma API real: lista de
campeonatos (`(tabs)/championships.tsx`, com botão "Criar campeonato" e
linhas clicáveis) → overview do campeonato (ações condicionadas a
`status`/papel do viewer) → chaveamento (`ScrollView` horizontal, confirma
visualmente rodada 1 com as 2 semifinais, coluna "Final" e seção separada
"Disputa de 3º lugar" — exatamente o caso de borda de `BracketDto.entries`
ter 2 elementos na última rodada) → classificação (2 grupos, times e saldo
corretos) → conquistas do time (🥇 Campeão) → perfil de carreira do atleta
(estatística de carreira, prêmio e conquista todos aparecendo juntos) →
formulário de criar campeonato (troca de formato LEAGUE→KNOCKOUT troca
"Turno e returno" por "Disputa de 3º lugar" ao vivo, confirmando a lógica
condicional) → busca de time pra convidar (`useTeamSearchQuery`, resultado
já filtrado pelo esporte do campeonato) → tela de registrar estatística
(participantes + campos por `StatDefinitionDto` do esporte, pré-populado
com o valor já salvo).

Único achado: o botão "Convidar" de cada linha da busca de time usa o mesmo
estado `isPending` da mutation pra todas as linhas — clicar em uma faz as
outras piscarem "carregando" por um instante, mesmo sem enviar request
nenhuma por elas. Cosmético (autocorrige assim que a mutation resolve, sem
efeito nos dados) e seguindo o mesmo padrão já usado em
`team/[id]/roster.tsx` pra aprovar/rejeitar membro pendente — não é
regressão desta fatia, não bloqueia.

### Fase 4 — Demo
Estados vazios que ensinam o próximo passo · skeletons · push · seed de dados
realistas · EAS preview build · ensaio do roteiro.

---

## Verificação

1. `npx tsc --noEmit` limpo; app sobe no Expo Go contra a API deployada.
2. **Refresh single-flight** (teste 7 da Fase 1) — o que mais importa.
3. Deep link de convite abre o app e entra no time.
4. Fluxo completo das duas verticais num aparelho físico, com a API na nuvem.
5. Modo avião no meio da escalação: a mutation entra na fila e sobe ao voltar.
6. Papéis: conta só-atleta não vê ações de comissão em lugar nenhum.
