import { API_BASE_URL } from "./env";
import { ApiError, NetworkError, type ProblemDetail } from "./errors";
import { getRefreshToken } from "../session/secureStore";
import { useSessionStore } from "../session/store";
import type { AuthResponse } from "../session/types";

/**
 * Item mais crítico do app (ver docs/FRONTEND_PLAN.md, armadilha #1).
 *
 * /auth/refresh ROTACIONA o token e revoga TODAS as sessões se um token já
 * rotacionado for reapresentado. O access token dura só 15min, então é normal
 * várias queries expirarem juntas (a Home dispara várias de uma vez). Sem
 * essa proteção, cada 401 dispararia seu próprio refresh; o segundo chegaria
 * com um refresh token já morto e derrubaria o usuário de todos os
 * dispositivos.
 *
 * Por isso: um único refresh em voo por vez. Todo 401 concorrente aguarda a
 * MESMA promise em vez de disparar a sua própria.
 */
let inFlight: Promise<string> | null = null;

export function refreshAccessToken(): Promise<string> {
  if (!inFlight) {
    inFlight = doRefresh().finally(() => {
      inFlight = null;
    });
  }
  return inFlight;
}

async function doRefresh(): Promise<string> {
  const refreshToken = await getRefreshToken();
  if (!refreshToken) {
    await useSessionStore.getState().clearSession();
    throw new ApiError(401, { code: "NO_REFRESH_TOKEN", detail: "Sessão não encontrada." });
  }

  let response: Response;
  try {
    response = await fetch(`${API_BASE_URL}/auth/refresh`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ refreshToken }),
    });
  } catch (cause) {
    // Falha de rede no refresh não desloga o usuário — pode tentar de novo depois.
    throw new NetworkError(cause);
  }

  if (!response.ok) {
    const problem = (await response.json().catch(() => null)) as ProblemDetail | null;
    // Token inválido, expirado ou reutilizado: não há recuperação, limpa a sessão.
    await useSessionStore.getState().clearSession();
    throw new ApiError(response.status, problem ?? { code: "REFRESH_FAILED", detail: "Falha ao renovar sessão." });
  }

  const auth = (await response.json()) as AuthResponse;
  await useSessionStore.getState().setSession(auth);
  return auth.accessToken;
}
