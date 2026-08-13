import { Stack } from "expo-router";

/**
 * Stack que envolve as tabs — telas de detalhe futuras (team/[id], match/[id],
 * championship/[id], user/[id]) entram aqui como irmãs de (tabs) nas próximas fases.
 */
export default function AppLayout() {
  return (
    <Stack screenOptions={{ headerShown: false }}>
      <Stack.Screen name="(tabs)" />
      <Stack.Screen name="nickname" options={{ presentation: "modal", headerShown: true, title: "Apelido" }} />
    </Stack>
  );
}
