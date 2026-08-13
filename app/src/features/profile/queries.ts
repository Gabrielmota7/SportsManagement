import { useQuery } from "@tanstack/react-query";
import { profileApi } from "./api";

export const profileKeys = {
  detail: (userId: string) => ["profile", userId] as const,
};

export function useProfileQuery(userId: string) {
  return useQuery({
    queryKey: profileKeys.detail(userId),
    queryFn: () => profileApi.get(userId),
    enabled: !!userId,
  });
}
