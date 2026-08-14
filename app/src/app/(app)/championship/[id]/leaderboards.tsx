import { ActivityIndicator, Text, View } from "react-native";
import { Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { EmptyState } from "@/components/ui/EmptyState";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useLeaderboardsQuery } from "@/features/stats/queries";

export default function LeaderboardsScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const leaderboards = useLeaderboardsQuery(id);

  if (leaderboards.isLoading) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Leaderboards" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  if (leaderboards.isError) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Leaderboards" }} />
        <Text style={[theme.typography.body, { color: theme.colors.danger }]}>{messageForError(leaderboards.error)}</Text>
      </Screen>
    );
  }

  const boards = (leaderboards.data ?? []).filter((b) => b.entries.length > 0);

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Leaderboards" }} />
      {boards.length === 0 ? (
        <EmptyState title="Ainda sem estatísticas" description="Os rankings aparecem aqui conforme as partidas registram estatística." />
      ) : (
        boards.map((board) => (
          <View key={board.statCode} style={{ marginBottom: 24 }}>
            <Text style={[theme.typography.label, { color: theme.colors.textMuted, marginBottom: 10, textTransform: "uppercase" }]}>
              {board.statLabel}
            </Text>
            {board.entries.map((entry, index) => (
              <View
                key={entry.userId}
                style={{
                  flexDirection: "row",
                  alignItems: "center",
                  backgroundColor: theme.colors.surface,
                  borderRadius: theme.radii.md,
                  padding: 12,
                  marginBottom: 6,
                }}
              >
                <Text style={[theme.typography.bodyStrong, { color: theme.colors.textMuted, width: 28 }]}>{index + 1}º</Text>
                <View style={{ flex: 1 }}>
                  <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{entry.displayName}</Text>
                  <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>{entry.teamName}</Text>
                </View>
                <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{entry.value}</Text>
              </View>
            ))}
          </View>
        ))
      )}
    </Screen>
  );
}
