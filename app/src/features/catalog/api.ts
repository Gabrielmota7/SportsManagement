import { http } from "../../lib/http/client";
import type { AgeCategoryDto, SportDto, StatDefinitionDto } from "./types";

export const catalogApi = {
  sports: () => http.get<SportDto[]>("/sports"),
  ageCategories: () => http.get<AgeCategoryDto[]>("/age-categories"),
  statDefinitions: (sportCode: string) => http.get<StatDefinitionDto[]>(`/sports/${sportCode}/stat-definitions`),
};
