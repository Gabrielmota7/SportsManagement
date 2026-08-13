import { http } from "../../lib/http/client";
import type { AthleteProfileDto } from "./types";

export const profileApi = {
  get: (userId: string) => http.get<AthleteProfileDto>(`/users/${userId}/profile`),
};
