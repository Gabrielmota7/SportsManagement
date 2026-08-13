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
