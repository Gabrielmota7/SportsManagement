import { create } from "zustand";
import type { Gender } from "./types";

/**
 * Rascunho local do onboarding — role e nascimento vivem em telas separadas
 * mas viram UMA chamada só (POST /users/me/onboarding) na última etapa.
 */
interface OnboardingDraftState {
  isCoach: boolean;
  isAthlete: boolean;
  gender: Gender | undefined;
  profileVisibilityPrivate: boolean;
  setRole: (role: { isCoach: boolean; isAthlete: boolean }) => void;
  setGender: (gender: Gender | undefined) => void;
  setVisibilityPrivate: (value: boolean) => void;
  reset: () => void;
}

export const useOnboardingDraftStore = create<OnboardingDraftState>((set) => ({
  isCoach: false,
  isAthlete: false,
  gender: undefined,
  profileVisibilityPrivate: false,
  setRole: (role) => set(role),
  setGender: (gender) => set({ gender }),
  setVisibilityPrivate: (profileVisibilityPrivate) => set({ profileVisibilityPrivate }),
  reset: () => set({ isCoach: false, isAthlete: false, gender: undefined, profileVisibilityPrivate: false }),
}));
