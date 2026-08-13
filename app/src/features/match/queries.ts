import { useQuery } from "@tanstack/react-query";
import { matchApi } from "./api";
import { useSessionStore } from "../../lib/session/store";

export const matchKeys = {
  agenda: ["match", "agenda"] as const,
};

export function useAgendaQuery() {
  const status = useSessionStore((s) => s.status);
  return useQuery({
    queryKey: matchKeys.agenda,
    queryFn: () => matchApi.agenda(),
    enabled: status === "authenticated",
  });
}
