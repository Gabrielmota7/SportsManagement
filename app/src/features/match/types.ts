export type MatchKind = "FRIENDLY" | "CHAMPIONSHIP";
export type MatchStatus = "SCHEDULED" | "IN_PROGRESS" | "FINISHED" | "CANCELLED";
export type VotingStatus = "NOT_OPEN" | "OPEN" | "CLOSED";
export type LineupRole = "STARTER" | "BENCH" | "ABSENT";
export type AbsenceReason = "NO_SHOW" | "INJURED" | "SUSPENDED" | "EXCUSED";

/** Espelha com.sportsapp.match.dto.MatchDto. */
export interface MatchDto {
  id: string;
  sportCode: string;
  kind: MatchKind;
  championshipId: string | null;
  round: number | null;
  groupIndex: number | null;
  homeTeamId: string;
  homeTeamName: string;
  awayTeamId: string | null;
  awayTeamName: string | null;
  scheduledAt: string;
  location: string | null;
  status: MatchStatus;
  homeScore: number | null;
  awayScore: number | null;
  winnerTeamId: string | null;
  finishedAt: string | null;
  votingStatus: VotingStatus;
  votingClosesAt: string | null;
  createdAt: string;
}

/** Espelha com.sportsapp.match.dto.MatchParticipantDto. */
export interface MatchParticipantDto {
  userId: string;
  teamId: string;
  displayName: string;
  lineupRole: LineupRole;
  absenceReason: AbsenceReason | null;
  positionCode: string | null;
  jerseyNumber: number | null;
  gender: "MALE" | "FEMALE" | "MIXED" | null;
}

/** Espelha com.sportsapp.match.dto.MatchDetailDto. */
export interface MatchDetailDto {
  match: MatchDto;
  /** null se o viewer não é membro ativo de nenhuma das duas equipes. */
  participants: MatchParticipantDto[] | null;
}

/** Espelha com.sportsapp.match.dto.CreateMatchRequest. */
export interface CreateMatchRequest {
  awayTeamId?: string;
  awayTeamName?: string;
  /** ISO instant, precisa ser futuro. */
  scheduledAt: string;
  location?: string;
}

/** Espelha com.sportsapp.match.dto.LineupEntry. */
export interface LineupEntry {
  userId: string;
  lineupRole: LineupRole;
  absenceReason?: AbsenceReason;
  positionCode?: string;
  jerseyNumber?: number;
}

/** Espelha com.sportsapp.match.dto.SetLineupRequest. */
export interface SetLineupRequest {
  entries: LineupEntry[];
}

/** Espelha com.sportsapp.match.dto.FinishMatchRequest. */
export interface FinishMatchRequest {
  homeScore: number;
  awayScore: number;
  /** Só obrigatório se o backend responder 422 WINNER_REQUIRED num empate. */
  winnerTeamId?: string;
}
