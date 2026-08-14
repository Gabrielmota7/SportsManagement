import { http } from "../../lib/http/client";
import type {
  CreateInviteRequest,
  CreateTeamRequest,
  InviteDto,
  InvitePreviewDto,
  JoinTeamRequest,
  JoinTeamResponse,
  MyTeamDto,
  TeamAchievementDto,
  TeamDetailDto,
  TeamDto,
  TeamMemberDto,
  TeamSearchResultDto,
} from "./types";
import type { PendingChampionshipInviteDto } from "../championship/types";

export const teamApi = {
  myTeams: () => http.get<MyTeamDto[]>("/users/me/teams"),
  create: (body: CreateTeamRequest) => http.post<TeamDto>("/teams", body),
  detail: (teamId: string) => http.get<TeamDetailDto>(`/teams/${teamId}`),
  createInviteLink: (teamId: string, body: CreateInviteRequest = {}) =>
    http.post<InviteDto>(`/teams/${teamId}/invite-link`, body),
  previewInvite: (token: string) => http.get<InvitePreviewDto>(`/team-invites/${token}/preview`),
  join: (teamId: string, body: JoinTeamRequest) => http.post<JoinTeamResponse>(`/teams/${teamId}/join`, body),
  achievements: (teamId: string) => http.get<TeamAchievementDto[]>(`/teams/${teamId}/achievements`),
  pendingMembers: (teamId: string) => http.get<TeamMemberDto[]>(`/teams/${teamId}/members/pending`),
  approveMember: (teamId: string, userId: string) =>
    http.post<TeamMemberDto>(`/teams/${teamId}/members/${userId}/approve`),
  rejectMember: (teamId: string, userId: string) =>
    http.post<void>(`/teams/${teamId}/members/${userId}/reject`),
  championshipInvites: (teamId: string) =>
    http.get<PendingChampionshipInviteDto[]>(`/teams/${teamId}/championship-invites`),
  search: (q: string, sportCode?: string) =>
    http.get<TeamSearchResultDto[]>("/teams/search", { q, sportCode }),
};
