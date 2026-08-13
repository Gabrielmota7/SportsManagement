import { http } from "../../lib/http/client";
import type { CastVoteRequest, MatchRatingSummaryDto } from "./types";

export const votingApi = {
  castVote: (matchId: string, body: CastVoteRequest) => http.post<void>(`/matches/${matchId}/votes`, body),
  ratings: (matchId: string) => http.get<MatchRatingSummaryDto[]>(`/matches/${matchId}/ratings`),
};
