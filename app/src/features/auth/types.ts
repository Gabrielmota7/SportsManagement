export type { AuthResponse, DeviceInfo, UserProfileDto } from "../../lib/session/types";

export type Gender = "MALE" | "FEMALE" | "MIXED";

export interface RegisterRequest {
  email: string;
  password: string;
  displayName: string;
  device?: import("../../lib/session/types").DeviceInfo;
}

export interface LoginRequest {
  email: string;
  password: string;
  device?: import("../../lib/session/types").DeviceInfo;
}

export interface OnboardingRequest {
  isCoach: boolean;
  isAthlete: boolean;
  /** ISO date (yyyy-MM-dd) — gate de 16 anos no backend. */
  birthDate: string;
  gender?: Gender;
  profileVisibilityPrivate?: boolean;
}

export interface SetNicknameRequest {
  nickname: string;
}

export interface UserSearchResultDto {
  id: string;
  displayName: string;
  nickname: string | null;
  photoUrl: string | null;
}
