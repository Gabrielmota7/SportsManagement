/**
 * Celular físico não alcança `localhost` — precisa do IP LAN da máquina ou
 * da API deployada. Ver docs/FRONTEND_PLAN.md.
 */
const DEFAULT_BASE_URL = "http://localhost:8080/api/v1";

export const API_BASE_URL = (process.env.EXPO_PUBLIC_API_URL ?? DEFAULT_BASE_URL).replace(/\/+$/, "");
