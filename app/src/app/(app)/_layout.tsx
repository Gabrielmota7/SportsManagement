import { useEffect } from "react";
import { Stack, useRouter, usePathname } from "expo-router";
import { usePendingInviteStore } from "../../lib/session/pendingInvite";

/**
 * Stack que envolve as tabs — telas de detalhe (team/[id], match/[id],
 * invite/[token], user/[id]) entram aqui como irmãs de (tabs).
 */
export default function AppLayout() {
  const router = useRouter();
  const pathname = usePathname();
  const pendingInviteToken = usePendingInviteStore((s) => s.token);
  const clearPendingInvite = usePendingInviteStore((s) => s.clear);

  // Se o app abriu por um link de convite antes do login/cadastro, pula a
  // Home e vai direto pro convite assim que a sessão fica pronta.
  useEffect(() => {
    if (!pendingInviteToken) return;
    clearPendingInvite();
    if (pathname !== `/invite/${pendingInviteToken}`) {
      router.replace(`/invite/${pendingInviteToken}`);
    }
  }, [pendingInviteToken]);

  return (
    <Stack screenOptions={{ headerShown: false }}>
      <Stack.Screen name="(tabs)" />
      <Stack.Screen name="nickname" options={{ presentation: "modal", headerShown: true, title: "Apelido" }} />
    </Stack>
  );
}
