import { ApiError } from "../http/errors";

/**
 * code -> mensagem PT-BR. Lista completa de códigos:
 * grep -rhoE '"[A-Z][A-Z0-9_]{3,}"' ../src/main/kotlin (a partir de app/).
 * Aqui só os que mais aparecem na UX (ver docs/FRONTEND_PLAN.md).
 */
export const ERROR_MESSAGES: Record<string, string> = {
  PLAN_LIMIT_REACHED: "Seu plano permite 1 equipe.",
  NICKNAME_TAKEN: "Esse apelido já está em uso.",
  NICKNAME_ALREADY_SET: "Seu apelido já foi definido e não pode ser trocado.",
  MINIMUM_AGE_NOT_MET: "É preciso ter 16 anos ou mais.",
  NOT_IN_CHAMPIONSHIP_ROSTER: "Esse atleta não está inscrito no campeonato por esta equipe.",
  VOTING_CLOSED: "A janela de avaliação desta partida já fechou.",
  NOT_ELIGIBLE_TO_VOTE: "Você não pode avaliar este atleta.",
  DRAW_ALREADY_DONE: "O sorteio deste campeonato já foi feito.",
  CHAMPIONSHIP_NOT_STARTED: "Inicie o campeonato antes de sortear.",
  GROUP_STAGE_NOT_FINISHED: "Ainda há partidas da fase de grupos em aberto.",
  INVITE_EXPIRED: "Este convite não é mais válido.",
  INVITE_EXHAUSTED: "Este convite não é mais válido.",
  INVITE_REVOKED: "Este convite não é mais válido.",
  REFRESH_TOKEN_REUSED: "Sessão encerrada por segurança. Faça login novamente.",
  VALIDATION_FAILED: "Confira os campos destacados.",
  CANNOT_INVITE_TEMPORARY_TEAM: "Times temporários não podem ser convidados para um campeonato.",
  TEMPORARY_TEAM_ROSTER_FIXED: "O elenco deste time temporário já está definido.",
  ABSENCE_REASON_REQUIRED: "Informe o motivo da ausência.",
  CHAMPIONSHIP_NOT_FINISHED: "Disponível só depois que o campeonato terminar.",
  WINNER_NOT_IN_ROSTER: "Esse atleta não está no elenco deste time.",
  QUERY_TOO_SHORT: "Digite pelo menos 2 caracteres para buscar.",
  UNAUTHENTICATED: "Sua sessão expirou. Faça login novamente.",
  PROFILE_PRIVATE: "Este perfil é privado.",
  INVALID_INVITE_TOKEN: "Este convite não é válido.",
  MEMBER_NOT_PENDING: "Este atleta não está mais aguardando aprovação.",
  MATCH_NOT_EDITABLE: "Só é possível editar a escalação antes da partida.",
  MATCH_ALREADY_CLOSED: "Esta partida já foi encerrada.",
  MATCH_NOT_FINISHED: "A partida ainda não terminou.",
  NOT_TEAM_STAFF: "Apenas a comissão técnica pode fazer isso.",
  NOT_TEAM_MEMBER: "Você não faz parte desta equipe.",
  NOT_PARTICIPANT: "Este atleta não participou desta partida.",
  JERSEY_TAKEN: "Esse número de camisa já está em uso.",
  WINNER_REQUIRED: "Escolha quem venceu a partida.",
  NO_SELF_VOTE: "Você não pode avaliar a si mesmo.",
  TARGET_NOT_PARTICIPANT: "Este atleta não participou desta partida.",
  TARGET_DID_NOT_PLAY: "Não é possível avaliar quem não esteve presente.",
  COMMENT_ONLY_COACH: "Só o técnico pode deixar comentário na avaliação.",
  UNKNOWN_SPORT: "Esporte inválido ou indisponível.",
  CATEGORY_UNAVAILABLE: "Categoria indisponível.",
  ROLE_REQUIRED: "Seu perfil não tem permissão para isso.",
  ONBOARDING_REQUIRED: "Complete seu cadastro antes de continuar.",
  OPPONENT_REQUIRED: "Informe o adversário.",
  UNKNOWN_OPPONENT_TEAM: "Time adversário não encontrado.",
  SAME_TEAM: "O adversário não pode ser o mesmo time.",
  SPORT_MISMATCH: "Os dois times precisam jogar o mesmo esporte.",
  UNKNOWN_POSITION: "Posição inválida para este esporte.",
  COACH_LIMIT_REACHED: "Você já é comissão técnica no limite de times permitido.",
  INVALID_INVITE_ROLE: "Este convite não pode conceder esse papel.",
  CHAMPIONSHIP_ALREADY_STARTED: "Este campeonato já foi iniciado.",
  CHAMPIONSHIP_NOT_IN_PROGRESS: "Só é possível fazer isso com o campeonato em andamento.",
  NOT_CHAMPIONSHIP_ADMIN: "Apenas o administrador do campeonato pode fazer isso.",
  CHAMPIONSHIP_FINISHED: "Este campeonato já foi encerrado.",
  CONFIRMATION_REQUIRED: "Confirme a ação antes de continuar.",
  ALREADY_CHAMPIONSHIP_STAFF: "Esta pessoa já faz parte da comissão do campeonato.",
  CHAMPIONSHIP_STAFF_LIMIT_REACHED: "Limite de moderadores do campeonato atingido.",
  CANNOT_REMOVE_ADMIN: "O administrador não pode ser removido.",
  NOT_CHAMPIONSHIP_STAFF: "Apenas a comissão do campeonato pode fazer isso.",
  REGISTRATION_CLOSED: "As inscrições deste campeonato já fecharam.",
  UNKNOWN_TEAM: "Time não encontrado.",
  TEAM_ALREADY_INVITED: "Este time já foi convidado.",
  INVITE_NOT_PENDING: "Este convite não está mais pendente.",
  ROSTER_SIZE_OUT_OF_RANGE: "O tamanho do elenco está fora do permitido pelo campeonato.",
  TEAM_NOT_ACCEPTED: "Este time ainda não foi aceito no campeonato.",
  NOT_ENOUGH_TEAMS: "É preciso pelo menos 2 equipes aceitas pra sortear.",
  MISSING_GROUP_CONFIG: "Informe o número de grupos e de classificados por grupo.",
  INVALID_GROUP_COUNT: "O número de times precisa ser divisível pelo número de grupos.",
  GROUP_SIZE_MUST_BE_EVEN: "Cada grupo precisa ter um número par de times.",
  INVALID_QUALIFIERS_PER_GROUP: "Número de classificados por grupo inválido.",
  NOT_A_KNOCKOUT_CHAMPIONSHIP: "Campeonato de liga não tem chaveamento.",
  KNOCKOUT_ALREADY_STARTED: "A fase final já foi gerada.",
  GROUP_STAGE_NOT_DRAWN: "Sorteie a fase de grupos antes de iniciar o mata-mata.",
  NO_STANDINGS_FOR_FORMAT: "Campeonato mata-mata não tem classificação — veja o chaveamento.",
  UNKNOWN_STAT: "Estatística inválida para este esporte.",
  INVALID_FORMAT_OPTION: "Esta opção não se aplica ao formato escolhido.",
  ROSTER_RANGE_INVALID: "O máximo do elenco não pode ser menor que o mínimo.",
  PARTICIPANT_ABSENT: "Não é possível registrar estatística de quem esteve ausente.",
  INVALID_STAT_VALUE: "Valor inválido para esta estatística.",
};

const FALLBACK_MESSAGE = "Algo deu errado. Tente novamente.";

export function messageForError(error: unknown): string {
  if (error instanceof ApiError) {
    return ERROR_MESSAGES[error.code] ?? error.message ?? FALLBACK_MESSAGE;
  }
  if (error instanceof Error && error.name === "NetworkError") {
    return "Sem conexão com o servidor. Verifique sua internet.";
  }
  return FALLBACK_MESSAGE;
}
