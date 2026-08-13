import { http } from "../../lib/http/client";
import type { MyTeamDto } from "./types";

export const teamApi = {
  myTeams: () => http.get<MyTeamDto[]>("/users/me/teams"),
};
