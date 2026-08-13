import { useQuery } from "@tanstack/react-query";
import { championshipApi } from "./api";
import { useSessionStore } from "../../lib/session/store";

export const championshipKeys = {
  mine: ["championship", "mine"] as const,
};

export function useMyChampionshipsQuery() {
  const status = useSessionStore((s) => s.status);
  return useQuery({
    queryKey: championshipKeys.mine,
    queryFn: championshipApi.mine,
    enabled: status === "authenticated",
  });
}
