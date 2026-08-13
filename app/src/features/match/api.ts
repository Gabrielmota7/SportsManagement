import { http } from "../../lib/http/client";
import type { MatchDto } from "./types";

export const matchApi = {
  /** Agenda unificada. Default do backend: -7d a +90d quando `from`/`to` omitidos. */
  agenda: (from?: string, to?: string) => http.get<MatchDto[]>("/users/me/matches", { from, to }),
};
