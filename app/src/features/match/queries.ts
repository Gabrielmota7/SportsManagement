import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { matchApi } from "./api";
import type { CreateMatchRequest, FinishMatchRequest, SetLineupRequest } from "./types";
import { useSessionStore } from "../../lib/session/store";

export const matchKeys = {
  agenda: ["match", "agenda"] as const,
  detail: (matchId: string) => ["match", "detail", matchId] as const,
  teamMatches: (teamId: string) => ["match", "teamMatches", teamId] as const,
};

export function useAgendaQuery() {
  const status = useSessionStore((s) => s.status);
  return useQuery({
    queryKey: matchKeys.agenda,
    queryFn: () => matchApi.agenda(),
    enabled: status === "authenticated",
  });
}

export function useMatchDetailQuery(matchId: string) {
  return useQuery({
    queryKey: matchKeys.detail(matchId),
    queryFn: () => matchApi.detail(matchId),
    enabled: !!matchId,
  });
}

export function useTeamMatchesQuery(teamId: string) {
  return useQuery({
    queryKey: matchKeys.teamMatches(teamId),
    queryFn: () => matchApi.teamMatches(teamId),
    enabled: !!teamId,
  });
}

export function useCreateMatchMutation(teamId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateMatchRequest) => matchApi.create(teamId, body),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: matchKeys.agenda });
      queryClient.invalidateQueries({ queryKey: matchKeys.teamMatches(teamId) });
    },
  });
}

export function useSetLineupMutation(matchId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: SetLineupRequest) => matchApi.setLineup(matchId, body),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: matchKeys.detail(matchId) }),
  });
}

export function useFinishMatchMutation(matchId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: FinishMatchRequest) => matchApi.finish(matchId, body),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: matchKeys.detail(matchId) });
      queryClient.invalidateQueries({ queryKey: matchKeys.agenda });
    },
  });
}
