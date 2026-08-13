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
