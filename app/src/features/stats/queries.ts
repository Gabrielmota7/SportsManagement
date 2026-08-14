import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { statsApi } from "./api";
import type { SetMatchStatsRequest } from "./types";

export const statsKeys = {
  forMatch: (matchId: string) => ["stats", "match", matchId] as const,
  leaderboards: (championshipId: string) => ["stats", "leaderboards", championshipId] as const,
};

export function useMatchStatsQuery(matchId: string) {
  return useQuery({
    queryKey: statsKeys.forMatch(matchId),
    queryFn: () => statsApi.forMatch(matchId),
    enabled: !!matchId,
  });
}

export function useSetMatchStatsMutation(matchId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: SetMatchStatsRequest) => statsApi.setStats(matchId, body),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: statsKeys.forMatch(matchId) }),
  });
}

export function useLeaderboardsQuery(championshipId: string) {
  return useQuery({
    queryKey: statsKeys.leaderboards(championshipId),
    queryFn: () => statsApi.leaderboards(championshipId),
    enabled: !!championshipId,
  });
}
