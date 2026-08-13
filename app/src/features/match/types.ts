export type MatchKind = "FRIENDLY" | "CHAMPIONSHIP";
export type MatchStatus = "SCHEDULED" | "IN_PROGRESS" | "FINISHED" | "CANCELLED";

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
  createdAt: string;
}
