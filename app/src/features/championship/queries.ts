import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { championshipApi } from "./api";
import type {
  CreateAwardRequest,
  CreateChampionshipMatchRequest,
  CreateChampionshipRequest,
  CreateTemporaryTeamRequest,
  InviteTeamRequest,
  RespondToInviteRequest,
  SetRosterRequest,
  TriggerDrawRequest,
} from "./types";
import { teamKeys } from "../team/queries";
import { useSessionStore } from "../../lib/session/store";

export const championshipKeys = {
  mine: ["championship", "mine"] as const,
  detail: (championshipId: string) => ["championship", "detail", championshipId] as const,
  bracket: (championshipId: string) => ["championship", "bracket", championshipId] as const,
  standings: (championshipId: string) => ["championship", "standings", championshipId] as const,
  awards: (championshipId: string) => ["championship", "awards", championshipId] as const,
};

export function useMyChampionshipsQuery() {
  const status = useSessionStore((s) => s.status);
  return useQuery({
    queryKey: championshipKeys.mine,
    queryFn: championshipApi.mine,
    enabled: status === "authenticated",
  });
}

export function useChampionshipDetailQuery(championshipId: string) {
  return useQuery({
    queryKey: championshipKeys.detail(championshipId),
    queryFn: () => championshipApi.detail(championshipId),
    enabled: !!championshipId,
  });
}

export function useCreateChampionshipMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateChampionshipRequest) => championshipApi.create(body),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: championshipKeys.mine }),
  });
}

export function useStartChampionshipMutation(championshipId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => championshipApi.start(championshipId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: championshipKeys.detail(championshipId) });
      queryClient.invalidateQueries({ queryKey: championshipKeys.mine });
    },
  });
}

export function useFinishChampionshipMutation(championshipId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => championshipApi.finish(championshipId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: championshipKeys.detail(championshipId) });
      queryClient.invalidateQueries({ queryKey: championshipKeys.mine });
    },
  });
}

export function useInviteTeamMutation(championshipId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: InviteTeamRequest) => championshipApi.inviteTeam(championshipId, body),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: championshipKeys.detail(championshipId) }),
  });
}

/** `teamId` fica fixo no hook (mesma tela sempre lista convites de 1 time só); `championshipId` varia por item da lista, então vai no mutate(). */
export function useRespondToChampionshipInviteMutation(teamId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ championshipId, ...body }: RespondToInviteRequest & { championshipId: string }) =>
      championshipApi.respondToInvite(championshipId, teamId, body),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({ queryKey: championshipKeys.detail(variables.championshipId) });
      queryClient.invalidateQueries({ queryKey: teamKeys.championshipInvites(teamId) });
    },
  });
}

export function useCreateTemporaryTeamMutation(championshipId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateTemporaryTeamRequest) => championshipApi.createTemporaryTeam(championshipId, body),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: championshipKeys.detail(championshipId) }),
  });
}

export function useSetChampionshipRosterMutation(championshipId: string, teamId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: SetRosterRequest) => championshipApi.setRoster(championshipId, teamId, body),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: championshipKeys.detail(championshipId) }),
  });
}

export function useCreateChampionshipMatchMutation(championshipId: string) {
  return useMutation({
    mutationFn: (body: CreateChampionshipMatchRequest) => championshipApi.createMatch(championshipId, body),
  });
}

export function useTriggerDrawMutation(championshipId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: TriggerDrawRequest) => championshipApi.draw(championshipId, body),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: championshipKeys.detail(championshipId) });
      queryClient.invalidateQueries({ queryKey: championshipKeys.bracket(championshipId) });
      queryClient.invalidateQueries({ queryKey: championshipKeys.standings(championshipId) });
    },
  });
}

export function useBracketQuery(championshipId: string) {
  return useQuery({
    queryKey: championshipKeys.bracket(championshipId),
    queryFn: () => championshipApi.bracket(championshipId),
    enabled: !!championshipId,
  });
}

export function useStandingsQuery(championshipId: string) {
  return useQuery({
    queryKey: championshipKeys.standings(championshipId),
    queryFn: () => championshipApi.standings(championshipId),
    enabled: !!championshipId,
  });
}

export function useCreateAwardMutation(championshipId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateAwardRequest) => championshipApi.createAward(championshipId, body),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: championshipKeys.awards(championshipId) }),
  });
}

export function useAwardsQuery(championshipId: string) {
  return useQuery({
    queryKey: championshipKeys.awards(championshipId),
    queryFn: () => championshipApi.listAwards(championshipId),
    enabled: !!championshipId,
  });
}
