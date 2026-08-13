import { http } from "../../lib/http/client";
import type { CreateMatchRequest, FinishMatchRequest, MatchDetailDto, MatchDto, MatchParticipantDto, SetLineupRequest } from "./types";

export const matchApi = {
  /** Agenda unificada. Default do backend: -7d a +90d quando `from`/`to` omitidos. */
  agenda: (from?: string, to?: string) => http.get<MatchDto[]>("/users/me/matches", { from, to }),
  detail: (matchId: string) => http.get<MatchDetailDto>(`/matches/${matchId}`),
  create: (teamId: string, body: CreateMatchRequest) => http.post<MatchDto>(`/teams/${teamId}/matches`, body),
  teamMatches: (teamId: string) => http.get<MatchDto[]>(`/teams/${teamId}/matches`),
  setLineup: (matchId: string, body: SetLineupRequest) =>
    http.put<MatchParticipantDto[]>(`/matches/${matchId}/lineup`, body),
  finish: (matchId: string, body: FinishMatchRequest) => http.post<MatchDto>(`/matches/${matchId}/finish`, body),
};
