import { create } from "zustand";
import type { AuthResponse, UserProfileDto } from "./types";
import { clearRefreshToken, setRefreshToken } from "./secureStore";

export type SessionStatus = "booting" | "authenticated" | "unauthenticated";

interface SessionState {
  status: SessionStatus;
  /** Só em memória — nunca persistido. Some ao fechar o app, e tudo bem: o boot refaz via refresh token. */
  accessToken: string | null;
  user: UserProfileDto | null;
  setSession: (auth: AuthResponse) => Promise<void>;
  setUser: (user: UserProfileDto) => void;
  markBooted: (session: { accessToken: string; user: UserProfileDto } | null) => void;
  clearSession: () => Promise<void>;
}

export const useSessionStore = create<SessionState>((set) => ({
  status: "booting",
  accessToken: null,
  user: null,

  setSession: async (auth) => {
    await setRefreshToken(auth.refreshToken);
    set({ status: "authenticated", accessToken: auth.accessToken, user: auth.user });
  },

  setUser: (user) => set({ user }),

  markBooted: (session) =>
    set(
      session
        ? { status: "authenticated", accessToken: session.accessToken, user: session.user }
        : { status: "unauthenticated", accessToken: null, user: null }
    ),

  clearSession: async () => {
    await clearRefreshToken();
    set({ status: "unauthenticated", accessToken: null, user: null });
  },
}));
