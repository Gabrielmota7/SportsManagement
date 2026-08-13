export type TeamMemberRole = "HEAD_COACH" | "ASSISTANT_COACH" | "ATHLETE";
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
