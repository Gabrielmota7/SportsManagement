import { FlatList, Text, View } from "react-native";
import { Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { EmptyState } from "@/components/ui/EmptyState";
import { useTheme } from "@/lib/design/theme";
import { useTeamAchievementsQuery } from "@/features/team/queries";

function placementLabel(placement: number): string {
  if (placement === 1) return "🥇 Campeão";
  if (placement === 2) return "🥈 Vice-campeão";
  if (placement === 3) return "🥉 Terceiro lugar";
  return `${placement}º lugar`;
}

export default function TeamAchievementsScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const achievements = useTeamAchievementsQuery(id);

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Conquistas" }} />
      <FlatList
        data={achievements.data ?? []}
        keyExtractor={(item) => item.championshipId}
        ListEmptyComponent={
          !achievements.isLoading ? (
            <EmptyState
              title="Nenhuma conquista ainda"
              description="Colocações em campeonatos do app aparecem aqui automaticamente."
            />
          ) : null
        }
        renderItem={({ item }) => (
          <View style={{ backgroundColor: theme.colors.surface, borderRadius: theme.radii.md, padding: 14, marginBottom: 10 }}>
            <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{placementLabel(item.placement)}</Text>
            <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginTop: 4 }]}>
              {item.championshipName}
            </Text>
          </View>
        )}
      />
    </Screen>
  );
}
