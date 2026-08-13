import { API_BASE_URL } from "./env";
import { ApiError, NetworkError, type ProblemDetail } from "./errors";
import { generateRequestId } from "./requestId";
import { refreshAccessToken } from "./refresh";
import { useSessionStore } from "../session/store";

export interface RequestOptions {
  method?: "GET" | "POST" | "PUT" | "DELETE";
  body?: unknown;
  query?: Record<string, string | number | boolean | undefined>;
  /** Rotas públicas (login, register, refresh) não devem tentar refresh em 401. */
  skipAuthRetry?: boolean;
}

function buildUrl(path: string, query?: RequestOptions["query"]): string {
  const url = new URL(`${API_BASE_URL}${path.startsWith("/") ? path : `/${path}`}`);
  if (query) {
    for (const [key, value] of Object.entries(query)) {
      if (value !== undefined) url.searchParams.set(key, String(value));
    }
  }
  return url.toString();
}

async function performFetch(path: string, options: RequestOptions, accessToken: string | null): Promise<Response> {
  const headers: Record<string, string> = {
    Accept: "application/json",
    "X-Request-Id": generateRequestId(),
  };
  if (options.body !== undefined) headers["Content-Type"] = "application/json";
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`;

  try {
    return await fetch(buildUrl(path, options.query), {
      method: options.method ?? "GET",
      headers,
      body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
    });
  } catch (cause) {
    throw new NetworkError(cause);
  }
}

async function parseBody<T>(response: Response): Promise<T> {
  if (response.status === 204) return undefined as T;
  const text = await response.text();
  if (!text) return undefined as T;
  return JSON.parse(text) as T;
}

/**
 * Único ponto que fala HTTP com o backend. Toda feature passa por aqui —
 * nunca por `fetch` direto (ver docs/FRONTEND_PLAN.md).
 */
export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const accessToken = useSessionStore.getState().accessToken;
  let response = await performFetch(path, options, accessToken);

  if (response.status === 401 && !options.skipAuthRetry) {
    const newToken = await refreshAccessToken(); // single-flight — ver lib/http/refresh.ts
    response = await performFetch(path, options, newToken);
  }

  if (!response.ok) {
    const problem = (await response.json().catch(() => null)) as ProblemDetail | null;
    throw new ApiError(response.status, problem ?? { code: "UNKNOWN", detail: `Erro ${response.status}` });
  }

  return parseBody<T>(response);
}

export const http = {
  get: <T>(path: string, query?: RequestOptions["query"]) => request<T>(path, { method: "GET", query }),
  post: <T>(path: string, body?: unknown, options?: Omit<RequestOptions, "method" | "body">) =>
    request<T>(path, { ...options, method: "POST", body }),
  put: <T>(path: string, body?: unknown, options?: Omit<RequestOptions, "method" | "body">) =>
    request<T>(path, { ...options, method: "PUT", body }),
  delete: <T>(path: string, options?: Omit<RequestOptions, "method">) => request<T>(path, { ...options, method: "DELETE" }),
};
