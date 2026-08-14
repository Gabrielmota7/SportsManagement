import { FlatList, Pressable, RefreshControl, Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { EmptyState } from "@/components/ui/EmptyState";
import { useTheme } from "@/lib/design/theme";
import { useTeamMatchesQuery } from "@/features/match/queries";

const STATUS_LABEL: Record<string, string> = {
  SCHEDULED: "Agendada",
  IN_PROGRESS: "Em andamento",
  FINISHED: "Encerrada",
  CANCELLED: "Cancelada",
};

export default function TeamMatchesScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const matches = useTeamMatchesQuery(id);

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Partidas" }} />
      <FlatList
        data={matches.data ?? []}
        keyExtractor={(item) => item.id}
        refreshControl={<RefreshControl refreshing={matches.isFetching} onRefresh={() => matches.refetch()} />}
        ListEmptyComponent={
          !matches.isLoading ? (
            <EmptyState title="Nenhuma partida ainda" description="Partidas criadas por este time aparecem aqui." />
          ) : null
        }
        renderItem={({ item }) => (
          <Pressable onPress={() => router.push(`/match/${item.id}`)}>
            <View
              style={{
                backgroundColor: theme.colors.surface,
                borderRadius: theme.radii.md,
                padding: 14,
                marginBottom: 10,
              }}
            >
              <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>
                {item.homeTeamName} x {item.awayTeamName ?? "A definir"}
              </Text>
              <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginTop: 4 }]}>
                {new Date(item.scheduledAt).toLocaleString("pt-BR", {
                  day: "2-digit",
                  month: "2-digit",
                  hour: "2-digit",
                  minute: "2-digit",
                })}{" "}
                · {STATUS_LABEL[item.status] ?? item.status}
                {item.status === "FINISHED" ? ` · ${item.homeScore} x ${item.awayScore}` : ""}
              </Text>
            </View>
          </Pressable>
        )}
      />
    </Screen>
  );
}
