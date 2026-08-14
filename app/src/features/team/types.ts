export type TeamMemberRole = "HEAD_COACH" | "ASSISTANT_COACH" | "ATHLETE";
export type MembershipStatus = "PENDING" | "ACTIVE" | "INACTIVE" | "REMOVED";
export type Gender = "MALE" | "FEMALE" | "MIXED";

/** Espelha com.sportsapp.team.dto.TeamDto. */
export interface TeamDto {
  id: string;
  name: string;
  sportCode: string;
  gender: Gender;
  category: string;
  city: string | null;
  logoUrl: string | null;
  createdAt: string;
}

/** Espelha com.sportsapp.team.dto.MyTeamDto. */
export interface MyTeamDto {
  team: TeamDto;
  role: TeamMemberRole;
  memberCount: number;
}

/** Espelha com.sportsapp.team.dto.TeamMemberDto. */
export interface TeamMemberDto {
  userId: string;
  displayName: string;
  photoUrl: string | null;
  role: TeamMemberRole;
  status: MembershipStatus;
  jerseyNumber: number | null;
  joinedAt: string;
  /** Naipe do atleta — null se ele nunca completou essa etapa do onboarding. */
  gender: Gender | null;
}

/** Espelha com.sportsapp.team.dto.TeamDetailDto. */
export interface TeamDetailDto {
  team: TeamDto;
  headCoach: TeamMemberDto | null;
  memberCount: number;
  /** null = visitante sem vínculo. */
  viewerRole: TeamMemberRole | null;
  members: TeamMemberDto[];
  /** Só vem preenchido quando o viewer é staff. */
  pendingCount: number | null;
}

/** Espelha com.sportsapp.team.dto.CreateTeamRequest. */
export interface CreateTeamRequest {
  name: string;
  sportCode: string;
  gender?: Gender;
  category?: string;
  city?: string;
  logoUrl?: string;
}

/** Espelha com.sportsapp.team.dto.CreateInviteRequest. */
export interface CreateInviteRequest {
  expiresInHours?: number;
  maxUses?: number;
  requiresApproval?: boolean;
  revokePrevious?: boolean;
  /** Papel concedido a quem entrar. HEAD_COACH nunca é aceito aqui. */
  roleGranted?: TeamMemberRole;
}

/** Espelha com.sportsapp.team.dto.InviteDto. */
export interface InviteDto {
  inviteId: string;
  url: string;
  deepLink: string;
  expiresAt: string;
  maxUses: number | null;
  requiresApproval: boolean;
  roleGranted: TeamMemberRole;
}

/** Espelha com.sportsapp.team.dto.InvitePreviewDto. */
export interface InvitePreviewDto {
  teamId: string;
  teamName: string;
  sportCode: string;
  logoUrl: string | null;
  requiresApproval: boolean;
  expiresAt: string;
  roleGranted: TeamMemberRole;
}

/** Espelha com.sportsapp.team.dto.JoinTeamRequest. */
export interface JoinTeamRequest {
  inviteToken: string;
  jerseyNumber?: number;
  positionCode?: string;
}

/** Espelha com.sportsapp.team.dto.JoinTeamResponse. */
export interface JoinTeamResponse {
  membershipId: string;
  teamId: string;
  status: MembershipStatus;
  alreadyMember: boolean;
  message: string;
}

/** Espelha com.sportsapp.team.dto.TeamAchievementDto. */
export interface TeamAchievementDto {
  championshipId: string;
  championshipName: string;
  placement: number;
  createdAt: string;
}

/** Espelha com.sportsapp.team.dto.TeamSearchResultDto. */
export interface TeamSearchResultDto {
  id: string;
  name: string;
  sportCode: string;
  logoUrl: string | null;
  category: string;
  city: string | null;
}
