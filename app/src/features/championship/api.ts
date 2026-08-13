import { http } from "../../lib/http/client";
import type { MyChampionshipDto } from "./types";

export const championshipApi = {
  mine: () => http.get<MyChampionshipDto[]>("/users/me/championships"),
};
