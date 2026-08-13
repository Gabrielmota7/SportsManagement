export type ChampionshipFormat = "LEAGUE" | "KNOCKOUT" | "GROUP_KNOCKOUT";
export type ChampionshipStatus = "REGISTRATION" | "IN_PROGRESS" | "FINISHED";
/** ADMIN vê sorteio/premiação, TEAM_STAFF vê elenco, PLAYER só acompanha. */
export type ChampionshipRelation = "ADMIN" | "MODERATOR" | "TEAM_STAFF" | "PLAYER";

/** Espelha com.sportsapp.championship.dto.ChampionshipDto. */
export interface ChampionshipDto {
  id: string;
  name: string;
  sportCode: string;
  logoUrl: string | null;
  minRosterSize: number;
  maxRosterSize: number;
  format: ChampionshipFormat;
  doubleRoundRobin: boolean;
  autoStartKnockoutPhase: boolean;
  thirdPlaceMatch: boolean;
  status: ChampionshipStatus;
  createdAt: string;
}

/** Espelha com.sportsapp.championship.dto.MyChampionshipDto. */
export interface MyChampionshipDto {
  championship: ChampionshipDto;
  relation: ChampionshipRelation;
}

/** Espelha com.sportsapp.championship.dto.PendingChampionshipInviteDto. */
export interface PendingChampionshipInviteDto {
  championshipId: string;
  championshipName: string;
  invitedAt: string;
}

/** Espelha com.sportsapp.championship.dto.ChampionshipAwardDto. */
export interface ChampionshipAwardDto {
  id: string;
  title: string;
  statCode: string | null;
  winnerUserId: string;
  winnerDisplayName: string;
  winnerTeamId: string;
  winnerTeamName: string;
  createdAt: string;
}
