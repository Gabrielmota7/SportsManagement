import { useQuery } from "@tanstack/react-query";
import { teamApi } from "./api";
import { useSessionStore } from "../../lib/session/store";

export const teamKeys = {
  myTeams: ["team", "mine"] as const,
};

export function useMyTeamsQuery() {
  const status = useSessionStore((s) => s.status);
  return useQuery({
    queryKey: teamKeys.myTeams,
    queryFn: teamApi.myTeams,
    enabled: status === "authenticated",
  });
}
