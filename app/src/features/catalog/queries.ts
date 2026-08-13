import { useQuery } from "@tanstack/react-query";
import { catalogApi } from "./api";

export const catalogKeys = {
  sports: ["catalog", "sports"] as const,
  ageCategories: ["catalog", "ageCategories"] as const,
};

export function useSportsQuery() {
  return useQuery({ queryKey: catalogKeys.sports, queryFn: catalogApi.sports, staleTime: Infinity });
}

export function useAgeCategoriesQuery() {
  return useQuery({ queryKey: catalogKeys.ageCategories, queryFn: catalogApi.ageCategories, staleTime: Infinity });
}
