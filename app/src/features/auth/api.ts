import { http } from "../../lib/http/client";
import type { AuthResponse, DeviceInfo, UserProfileDto } from "../../lib/session/types";
import type { LoginRequest, OnboardingRequest, RegisterRequest, SetNicknameRequest, UserSearchResultDto } from "./types";

// Rotas públicas: 401/403 aqui é credencial inválida, não sessão expirada — nunca dispara refresh.
const PUBLIC = { skipAuthRetry: true } as const;

export const authApi = {
  register: (body: RegisterRequest) => http.post<AuthResponse>("/auth/register", body, PUBLIC),
  login: (body: LoginRequest) => http.post<AuthResponse>("/auth/login", body, PUBLIC),
  loginWithGoogle: (idToken: string, device?: DeviceInfo) =>
    http.post<AuthResponse>("/auth/google", { idToken, device }, PUBLIC),
  logout: () => http.post<void>("/auth/logout"),
  requestPasswordReset: (email: string) => http.post<void>("/auth/password-reset/request", { email }, PUBLIC),
  confirmPasswordReset: (token: string, newPassword: string) =>
    http.post<void>("/auth/password-reset/confirm", { token, newPassword }, PUBLIC),
  verifyEmail: (token: string) => http.post<void>("/auth/email/verify", { token }, PUBLIC),
  resendVerification: () => http.post<void>("/users/me/email/resend-verification"),

  me: () => http.get<UserProfileDto>("/users/me"),
  onboarding: (body: OnboardingRequest) => http.post<UserProfileDto>("/users/me/onboarding", body),
  setNickname: (body: SetNicknameRequest) => http.put<UserProfileDto>("/users/me/nickname", body),
  search: (q: string) => http.get<UserSearchResultDto[]>("/users/search", { q }),
};
