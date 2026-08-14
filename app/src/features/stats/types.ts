/** Espelha com.sportsapp.stats.dto.MatchStatEntry. */
export interface MatchStatEntry {
  userId: string;
  statCode: string;
  /** Number no client; o backend valida como BigDecimal >= 0. */
  value: number;
}

/** Espelha com.sportsapp.stats.dto.SetMatchStatsRequest. */
export interface SetMatchStatsRequest {
  entries: MatchStatEntry[];
}

/** Espelha com.sportsapp.stats.dto.MatchPlayerStatDto. */
export interface MatchPlayerStatDto {
  userId: string;
  displayName: string;
  teamId: string;
  statCode: string;
  statLabel: string;
  value: number;
}

/** Espelha com.sportsapp.stats.dto.LeaderboardEntryDto. */
export interface LeaderboardEntryDto {
  userId: string;
  displayName: string;
  teamId: string;
  teamName: string;
  value: number;
}

/** Espelha com.sportsapp.stats.dto.StatLeaderboardDto. Top 10, sem paginação. */
export interface StatLeaderboardDto {
  statCode: string;
  statLabel: string;
  higherIsBetter: boolean;
  entries: LeaderboardEntryDto[];
}
