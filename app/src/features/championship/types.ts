export type ChampionshipFormat = "LEAGUE" | "KNOCKOUT" | "GROUP_KNOCKOUT";
export type ChampionshipStatus = "REGISTRATION" | "IN_PROGRESS" | "FINISHED";
/** ADMIN vê sorteio/premiação, TEAM_STAFF vê elenco, PLAYER só acompanha. */
export type ChampionshipRelation = "ADMIN" | "MODERATOR" | "TEAM_STAFF" | "PLAYER";
export type ChampionshipRole = "ADMIN" | "MODERATOR";
export type ChampionshipTeamStatus = "PENDING" | "ACCEPTED" | "DECLINED" | "REVOKED";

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

/** Espelha com.sportsapp.championship.dto.CreateChampionshipRequest. */
export interface CreateChampionshipRequest {
  name: string;
  sportCode: string;
  logoUrl?: string;
  minRosterSize: number;
  maxRosterSize: number;
  format: ChampionshipFormat;
  /** Só faz sentido com format LEAGUE ou GROUP_KNOCKOUT. */
  doubleRoundRobin?: boolean;
  /** Só faz sentido com format GROUP_KNOCKOUT. */
  autoStartKnockoutPhase?: boolean;
  /** Só faz sentido com format KNOCKOUT ou GROUP_KNOCKOUT. */
  thirdPlaceMatch?: boolean;
}

/** Espelha com.sportsapp.championship.dto.ChampionshipStaffDto. */
export interface ChampionshipStaffDto {
  userId: string;
  displayName: string;
  role: ChampionshipRole;
  addedAt: string;
}

/** Espelha com.sportsapp.championship.dto.ChampionshipTeamEntryDto. */
export interface ChampionshipTeamEntryDto {
  teamId: string;
  teamName: string;
  isTemporary: boolean;
  status: ChampionshipTeamStatus;
  rosterCount: number;
  createdAt: string;
  respondedAt: string | null;
}

/** Espelha com.sportsapp.championship.dto.ChampionshipDetailDto. */
export interface ChampionshipDetailDto {
  championship: ChampionshipDto;
  staff: ChampionshipStaffDto[];
  teams: ChampionshipTeamEntryDto[];
}

/** Espelha com.sportsapp.championship.dto.InviteTeamRequest. */
export interface InviteTeamRequest {
  teamId: string;
}

/** Espelha com.sportsapp.championship.dto.RespondToInviteRequest. */
export interface RespondToInviteRequest {
  accept: boolean;
}

/** Espelha com.sportsapp.championship.dto.TemporaryPlayerRequest. */
export interface TemporaryPlayerRequest {
  displayName: string;
  jerseyNumber?: number;
  positionCode?: string;
}

/** Espelha com.sportsapp.championship.dto.CreateTemporaryTeamRequest. */
export interface CreateTemporaryTeamRequest {
  name: string;
  logoUrl?: string;
  players: TemporaryPlayerRequest[];
}

/** Espelha com.sportsapp.championship.dto.SetRosterRequest. */
export interface SetRosterRequest {
  userIds: string[];
}

/** Espelha com.sportsapp.championship.dto.CreateChampionshipMatchRequest. */
export interface CreateChampionshipMatchRequest {
  homeTeamId: string;
  awayTeamId: string;
  /** ISO instant, precisa ser futuro. */
  scheduledAt: string;
  location?: string;
}

/** Espelha com.sportsapp.championship.dto.TriggerDrawRequest. */
export interface TriggerDrawRequest {
  /** ISO instant, precisa ser futuro. */
  startDate: string;
  roundIntervalDays?: number;
  /** Obrigatórios só quando format = GROUP_KNOCKOUT. */
  groupCount?: number;
  qualifiersPerGroup?: number;
}

/** Espelha com.sportsapp.championship.dto.DrawResultDto. */
export interface DrawResultDto {
  format: ChampionshipFormat;
  totalRounds: number;
  matchesCreated: number;
}

/** Espelha com.sportsapp.championship.dto.BracketEntryDto. Tudo null = ainda não definido. */
export interface BracketEntryDto {
  round: number;
  position: number;
  homeTeamId: string | null;
  homeTeamName: string | null;
  awayTeamId: string | null;
  awayTeamName: string | null;
  matchId: string | null;
}

/** Espelha com.sportsapp.championship.dto.BracketDto. */
export interface BracketDto {
  totalRounds: number;
  entries: BracketEntryDto[];
}

/** Espelha com.sportsapp.championship.dto.StandingRowDto. */
export interface StandingRowDto {
  teamId: string;
  teamName: string;
  played: number;
  won: number;
  drawn: number;
  lost: number;
  goalsFor: number;
  goalsAgainst: number;
  goalDiff: number;
  points: number;
}

/**
 * Espelha com.sportsapp.championship.dto.GroupStandingsDto. Pra format LEAGUE
 * o backend devolve 1 elemento com groupIndex=0 (grupo implícito, não um
 * grupo de verdade) — a UI não mostra esse número nesse caso.
 */
export interface GroupStandingsDto {
  groupIndex: number;
  rows: StandingRowDto[];
}

/** Espelha com.sportsapp.championship.dto.CreateAwardRequest. */
export interface CreateAwardRequest {
  title: string;
  /** Opcional — só pra contextualizar, o vencedor é sempre escolhido na mão. */
  statCode?: string;
  winnerUserId: string;
  winnerTeamId: string;
}
