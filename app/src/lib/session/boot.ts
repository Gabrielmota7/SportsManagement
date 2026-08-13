import { getRefreshToken } from "./secureStore";
import { useSessionStore } from "./store";
import { refreshAccessToken } from "../http/refresh";

/**
 * Chamado uma vez na raiz do app. Decide se existe sessão retomável antes de
 * qualquer tela renderizar — sem isso o app pisca a tela de login mesmo com
 * refresh token válido guardado.
 */
export async function bootSession(): Promise<void> {
  const token = await getRefreshToken();
  if (!token) {
    useSessionStore.getState().markBooted(null);
    return;
  }

  try {
    // /auth/refresh já devolve o UserProfileDto atualizado — mesma fonte que /users/me.
    await refreshAccessToken();
  } catch {
    // refreshAccessToken já limpa a sessão e marca "unauthenticated" em caso de falha.
  }
}
