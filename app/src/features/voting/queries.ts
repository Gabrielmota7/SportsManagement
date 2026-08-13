import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { votingApi } from "./api";
import type { CastVoteRequest } from "./types";

export const votingKeys = {
  ratings: (matchId: string) => ["voting", "ratings", matchId] as const,
};

export function useRatingsQuery(matchId: string) {
  return useQuery({
    queryKey: votingKeys.ratings(matchId),
    queryFn: () => votingApi.ratings(matchId),
    enabled: !!matchId,
  });
}

export function useCastVoteMutation(matchId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: CastVoteRequest) => votingApi.castVote(matchId, body),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: votingKeys.ratings(matchId) }),
  });
}
