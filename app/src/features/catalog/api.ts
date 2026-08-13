import { http } from "../../lib/http/client";
import type { AgeCategoryDto, SportDto } from "./types";

export const catalogApi = {
  sports: () => http.get<SportDto[]>("/sports"),
  ageCategories: () => http.get<AgeCategoryDto[]>("/age-categories"),
};
