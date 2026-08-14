import { http } from "../../lib/http/client";
import type {
  BracketDto,
  ChampionshipAwardDto,
  ChampionshipDetailDto,
  ChampionshipDto,
  ChampionshipTeamEntryDto,
  CreateAwardRequest,
  CreateChampionshipMatchRequest,
  CreateChampionshipRequest,
  CreateTemporaryTeamRequest,
  DrawResultDto,
  GroupStandingsDto,
  InviteTeamRequest,
  MyChampionshipDto,
  RespondToInviteRequest,
  SetRosterRequest,
  TriggerDrawRequest,
} from "./types";
import type { MatchDto } from "../match/types";

export const championshipApi = {
  mine: () => http.get<MyChampionshipDto[]>("/users/me/championships"),
  create: (body: CreateChampionshipRequest) => http.post<ChampionshipDto>("/championships", body),
  detail: (championshipId: string) => http.get<ChampionshipDetailDto>(`/championships/${championshipId}`),
  start: (championshipId: string) => http.post<ChampionshipDto>(`/championships/${championshipId}/start`),
  finish: (championshipId: string) => http.post<ChampionshipDto>(`/championships/${championshipId}/finish`),
  inviteTeam: (championshipId: string, body: InviteTeamRequest) =>
    http.post<ChampionshipTeamEntryDto>(`/championships/${championshipId}/teams/invite`, body),
  respondToInvite: (championshipId: string, teamId: string, body: RespondToInviteRequest) =>
    http.post<ChampionshipTeamEntryDto>(`/championships/${championshipId}/teams/${teamId}/respond`, body),
  createTemporaryTeam: (championshipId: string, body: CreateTemporaryTeamRequest) =>
    http.post<ChampionshipTeamEntryDto>(`/championships/${championshipId}/temporary-teams`, body),
  setRoster: (championshipId: string, teamId: string, body: SetRosterRequest) =>
    http.put<string[]>(`/championships/${championshipId}/teams/${teamId}/roster`, body),
  createMatch: (championshipId: string, body: CreateChampionshipMatchRequest) =>
    http.post<MatchDto>(`/championships/${championshipId}/matches`, body),
  draw: (championshipId: string, body: TriggerDrawRequest) =>
    http.post<DrawResultDto>(`/championships/${championshipId}/draw`, body),
  bracket: (championshipId: string) => http.get<BracketDto>(`/championships/${championshipId}/bracket`),
  standings: (championshipId: string) => http.get<GroupStandingsDto[]>(`/championships/${championshipId}/standings`),
  createAward: (championshipId: string, body: CreateAwardRequest) =>
    http.post<ChampionshipAwardDto>(`/championships/${championshipId}/awards`, body),
  listAwards: (championshipId: string) => http.get<ChampionshipAwardDto[]>(`/championships/${championshipId}/awards`),
};
