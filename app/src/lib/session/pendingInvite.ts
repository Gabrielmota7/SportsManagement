import { create } from "zustand";

/**
 * Token de convite capturado do deep link ANTES do login/cadastro — o guard
 * da raiz bloqueia (app)/invite/[token] pra quem não está autenticado, então
 * o token seria perdido sem isso. Não precisa persistir em disco: a
 * navegação de login/cadastro/onboarding até o app é tudo client-side,
 * dentro do mesmo processo JS.
 */
interface PendingInviteState {
  token: string | null;
  setToken: (token: string) => void;
  clear: () => void;
}

export const usePendingInviteStore = create<PendingInviteState>((set) => ({
  token: null,
  setToken: (token) => set({ token }),
  clear: () => set({ token: null }),
}));
