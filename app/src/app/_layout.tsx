import { useEffect, useState } from "react";
import { ActivityIndicator, View } from "react-native";
import { SafeAreaProvider } from "react-native-safe-area-context";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { Stack } from "expo-router";
import * as Linking from "expo-linking";
import { bootSession } from "../lib/session/boot";
import { useSessionStore } from "../lib/session/store";
import { usePendingInviteStore } from "../lib/session/pendingInvite";
import { useTheme } from "../lib/design/theme";

const queryClient = new QueryClient({
  defaultOptions: { queries: { retry: 1 }, mutations: { retry: 0 } },
});

export default function RootLayout() {
  return (
    <QueryClientProvider client={queryClient}>
      <SafeAreaProvider>
        <RootNavigator />
      </SafeAreaProvider>
    </QueryClientProvider>
  );
}

function RootNavigator() {
  const status = useSessionStore((s) => s.status);
  const user = useSessionStore((s) => s.user);
  const [bootStarted, setBootStarted] = useState(false);

  useEffect(() => {
    if (!bootStarted) {
      setBootStarted(true);
      void bootSession();
      // Se o app abriu por um deep link de convite, guarda o token antes do
      // guard de auth ter chance de descartar a rota original (não
      // autenticado -> cai em (auth), o /invite/{token} nunca chega a montar).
      void Linking.getInitialURL().then((url) => {
        const match = url?.match(/\/invite\/([^/?#]+)/);
        if (match) usePendingInviteStore.getState().setToken(match[1]);
      });
    }
  }, [bootStarted]);

  if (status === "booting") return <BootSplash />;

  const isAuthenticated = status === "authenticated";
  const onboardingCompleted = !!user?.onboardingCompleted;

  return (
    <Stack screenOptions={{ headerShown: false }}>
      <Stack.Protected guard={isAuthenticated && onboardingCompleted}>
        <Stack.Screen name="(app)" />
      </Stack.Protected>
      <Stack.Protected guard={isAuthenticated && !onboardingCompleted}>
        <Stack.Screen name="(onboarding)" />
      </Stack.Protected>
      <Stack.Protected guard={!isAuthenticated}>
        <Stack.Screen name="(auth)" />
      </Stack.Protected>
    </Stack>
  );
}

function BootSplash() {
  const theme = useTheme();
  return (
    <View style={{ flex: 1, alignItems: "center", justifyContent: "center", backgroundColor: theme.colors.background }}>
      <ActivityIndicator color={theme.colors.primary} />
    </View>
  );
}
