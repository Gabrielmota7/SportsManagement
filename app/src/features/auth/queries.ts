import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { authApi } from "./api";
import type { LoginRequest, OnboardingRequest, RegisterRequest, SetNicknameRequest } from "./types";
import { useSessionStore } from "../../lib/session/store";

export const authKeys = {
  me: ["auth", "me"] as const,
  search: (q: string) => ["auth", "search", q] as const,
};

export function useMeQuery() {
  const status = useSessionStore((s) => s.status);
  return useQuery({
    queryKey: authKeys.me,
    queryFn: authApi.me,
    enabled: status === "authenticated",
    staleTime: 60_000,
  });
}

export function useLoginMutation() {
  const setSession = useSessionStore((s) => s.setSession);
  return useMutation({
    mutationFn: (body: LoginRequest) => authApi.login(body),
    onSuccess: setSession,
  });
}

export function useRegisterMutation() {
  const setSession = useSessionStore((s) => s.setSession);
  return useMutation({
    mutationFn: (body: RegisterRequest) => authApi.register(body),
    onSuccess: setSession,
  });
}

export function useOnboardingMutation() {
  const queryClient = useQueryClient();
  const setUser = useSessionStore((s) => s.setUser);
  return useMutation({
    mutationFn: (body: OnboardingRequest) => authApi.onboarding(body),
    onSuccess: (user) => {
      setUser(user);
      queryClient.setQueryData(authKeys.me, user);
    },
  });
}

export function useSetNicknameMutation() {
  const queryClient = useQueryClient();
  const setUser = useSessionStore((s) => s.setUser);
  return useMutation({
    mutationFn: (body: SetNicknameRequest) => authApi.setNickname(body),
    onSuccess: (user) => {
      setUser(user);
      queryClient.setQueryData(authKeys.me, user);
    },
  });
}

export function useSearchUsersQuery(q: string) {
  return useQuery({
    queryKey: authKeys.search(q),
    queryFn: () => authApi.search(q),
    enabled: q.trim().length >= 2,
  });
}

export function useLogoutMutation() {
  const queryClient = useQueryClient();
  const clearSession = useSessionStore((s) => s.clearSession);
  return useMutation({
    mutationFn: () => authApi.logout(),
    onSettled: async () => {
      await clearSession();
      queryClient.clear();
    },
  });
}
