/** Espelha com.sportsapp.auth.dto.UserProfileDto — schema.gradle não gera isso, mantenha os dois em sincronia. */
export interface UserProfileDto {
  id: string;
  displayName: string;
  nickname: string | null;
  email: string | null;
  emailVerified: boolean;
  photoUrl: string | null;
  isCoach: boolean;
  isAthlete: boolean;
  onboardingCompleted: boolean;
  gender: "MALE" | "FEMALE" | "MIXED" | null;
}

/** Espelha com.sportsapp.auth.dto.AuthResponse. */
export interface AuthResponse {
  created: boolean;
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  user: UserProfileDto;
}

export interface DeviceInfo {
  fcmToken?: string;
  platform?: string;
  label?: string;
}
