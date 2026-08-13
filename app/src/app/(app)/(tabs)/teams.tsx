import { FlatList, Pressable, RefreshControl, Text, View } from "react-native";
import { router } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { EmptyState } from "@/components/ui/EmptyState";
import { Avatar } from "@/components/ui/Avatar";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { useMyTeamsQuery } from "@/features/team/queries";

export default function TeamsScreen() {
  const theme = useTheme();
  const teams = useMyTeamsQuery();

  return (
    <Screen>
      <Text style={[theme.typography.title, { color: theme.colors.text, marginBottom: 16 }]}>Meus times</Text>
      <FlatList
        data={teams.data ?? []}
        keyExtractor={(item) => item.team.id}
        refreshControl={<RefreshControl refreshing={teams.isFetching} onRefresh={() => teams.refetch()} />}
        ListHeaderComponent={
          <View style={{ marginBottom: 12 }}>
            <Button label="Criar time" onPress={() => router.push("/team/create")} />
          </View>
        }
        ListEmptyComponent={
          !teams.isLoading ? (
            <EmptyState
              title="Você ainda não tem um time"
              description="Crie um time ou entre em um pelo link de convite que a comissão compartilhar."
            />
          ) : null
        }
        renderItem={({ item }) => (
          <Pressable onPress={() => router.push(`/team/${item.team.id}`)}>
            <View
              style={{
                flexDirection: "row",
                alignItems: "center",
                gap: 12,
                backgroundColor: theme.colors.surface,
                borderRadius: theme.radii.md,
                padding: 14,
                marginBottom: 10,
              }}
            >
              <Avatar id={item.team.id} name={item.team.name} size={44} />
              <View style={{ flex: 1 }}>
                <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{item.team.name}</Text>
                <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
                  {item.team.category} · {item.memberCount} membro{item.memberCount === 1 ? "" : "s"}
                </Text>
              </View>
            </View>
          </Pressable>
        )}
      />
    </Screen>
  );
}
