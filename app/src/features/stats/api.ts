import { http } from "../../lib/http/client";
import type { MatchPlayerStatDto, SetMatchStatsRequest, StatLeaderboardDto } from "./types";

export const statsApi = {
  forMatch: (matchId: string) => http.get<MatchPlayerStatDto[]>(`/matches/${matchId}/stats`),
  setStats: (matchId: string, body: SetMatchStatsRequest) =>
    http.put<MatchPlayerStatDto[]>(`/matches/${matchId}/stats`, body),
  leaderboards: (championshipId: string) =>
    http.get<StatLeaderboardDto[]>(`/championships/${championshipId}/leaderboards`),
};
