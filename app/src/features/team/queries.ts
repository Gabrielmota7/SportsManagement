import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { teamApi } from "./api";
import type { CreateInviteRequest, CreateTeamRequest, JoinTeamRequest } from "./types";
import { useSessionStore } from "../../lib/session/store";

export const teamKeys = {
  myTeams: ["team", "mine"] as const,
  detail: (teamId: string) => ["team", "detail", teamId] as const,
  achievements: (teamId: string) => ["team", "achievements", teamId] as const,
  pendingMembers: (teamId: string) => ["team", "pendingMembers", teamId] as const,
  championshipInvites: (teamId: string) => ["team", "championshipInvites", teamId] as const,
  invitePreview: (token: string) => ["team", "invitePreview", token] as const,
  search: (q: string, sportCode?: string) => ["team", "search", q, sportCode ?? null] as const,
};

export function useMyTeamsQuery() {
  const status = useSessionStore((s) => s.status);
  return useQuery({
    queryKey: teamKeys.myTeams,
    queryFn: teamApi.myTeams,
    enabled: status === "authenticated",
  });
}

export function useTeamDetailQuery(teamId: string) {
  return useQuery({
    queryKey: teamKeys.detail(teamId),
    queryFn: () => teamApi.detail(teamId),
    enabled: !!teamId,
  });
}

export function useCreateTeamMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateTeamRequest) => teamApi.create(body),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: teamKeys.myTeams }),
  });
}

export function useCreateInviteLinkMutation(teamId: string) {
  return useMutation({
    mutationFn: (body: CreateInviteRequest = {}) => teamApi.createInviteLink(teamId, body),
  });
}

export function useInvitePreviewQuery(token: string) {
  return useQuery({
    queryKey: teamKeys.invitePreview(token),
    queryFn: () => teamApi.previewInvite(token),
    enabled: !!token,
    retry: false,
  });
}

export function useJoinTeamMutation(teamId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: JoinTeamRequest) => teamApi.join(teamId, body),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: teamKeys.myTeams }),
  });
}

export function useTeamAchievementsQuery(teamId: string) {
  return useQuery({
    queryKey: teamKeys.achievements(teamId),
    queryFn: () => teamApi.achievements(teamId),
    enabled: !!teamId,
  });
}

export function usePendingMembersQuery(teamId: string) {
  return useQuery({
    queryKey: teamKeys.pendingMembers(teamId),
    queryFn: () => teamApi.pendingMembers(teamId),
    enabled: !!teamId,
  });
}

export function useApproveMemberMutation(teamId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (userId: string) => teamApi.approveMember(teamId, userId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: teamKeys.pendingMembers(teamId) });
      queryClient.invalidateQueries({ queryKey: teamKeys.detail(teamId) });
    },
  });
}

export function useRejectMemberMutation(teamId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (userId: string) => teamApi.rejectMember(teamId, userId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: teamKeys.pendingMembers(teamId) });
      queryClient.invalidateQueries({ queryKey: teamKeys.detail(teamId) });
    },
  });
}

/** `query` deve vir só a partir de 2 caracteres — mesma regra do backend (QUERY_TOO_SHORT). */
export function useTeamSearchQuery(query: string, sportCode?: string) {
  return useQuery({
    queryKey: teamKeys.search(query, sportCode),
    queryFn: () => teamApi.search(query, sportCode),
    enabled: query.trim().length >= 2,
  });
}

export function useTeamChampionshipInvitesQuery(teamId: string) {
  return useQuery({
    queryKey: teamKeys.championshipInvites(teamId),
    queryFn: () => teamApi.championshipInvites(teamId),
    enabled: !!teamId,
  });
}
