import { useQuery } from "@tanstack/react-query";
import { catalogApi } from "./api";

export const catalogKeys = {
  sports: ["catalog", "sports"] as const,
  ageCategories: ["catalog", "ageCategories"] as const,
  statDefinitions: (sportCode: string) => ["catalog", "statDefinitions", sportCode] as const,
};

export function useSportsQuery() {
  return useQuery({ queryKey: catalogKeys.sports, queryFn: catalogApi.sports, staleTime: Infinity });
}

export function useAgeCategoriesQuery() {
  return useQuery({ queryKey: catalogKeys.ageCategories, queryFn: catalogApi.ageCategories, staleTime: Infinity });
}

export function useStatDefinitionsQuery(sportCode: string) {
  return useQuery({
    queryKey: catalogKeys.statDefinitions(sportCode),
    queryFn: () => catalogApi.statDefinitions(sportCode),
    enabled: !!sportCode,
    staleTime: Infinity,
  });
}
