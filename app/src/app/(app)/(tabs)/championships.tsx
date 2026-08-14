import { FlatList, Pressable, RefreshControl, Text, View } from "react-native";
import { router } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { EmptyState } from "@/components/ui/EmptyState";
import { Avatar } from "@/components/ui/Avatar";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { useMyChampionshipsQuery } from "@/features/championship/queries";

const STATUS_LABEL: Record<string, string> = {
  REGISTRATION: "Inscrições abertas",
  IN_PROGRESS: "Em andamento",
  FINISHED: "Encerrado",
};

export default function ChampionshipsScreen() {
  const theme = useTheme();
  const championships = useMyChampionshipsQuery();

  return (
    <Screen>
      <Text style={[theme.typography.title, { color: theme.colors.text, marginBottom: 16 }]}>Meus campeonatos</Text>
      <FlatList
        data={championships.data ?? []}
        keyExtractor={(item) => item.championship.id}
        refreshControl={<RefreshControl refreshing={championships.isFetching} onRefresh={() => championships.refetch()} />}
        ListHeaderComponent={
          <View style={{ marginBottom: 12 }}>
            <Button label="Criar campeonato" onPress={() => router.push("/championship/create")} />
          </View>
        }
        ListEmptyComponent={
          !championships.isLoading ? (
            <EmptyState
              title="Nenhum campeonato ainda"
              description="Campeonatos que você administra ou onde seu time está inscrito aparecem aqui."
            />
          ) : null
        }
        renderItem={({ item }) => (
          <Pressable onPress={() => router.push(`/championship/${item.championship.id}`)}>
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
              <Avatar id={item.championship.id} name={item.championship.name} size={44} />
              <View style={{ flex: 1 }}>
                <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{item.championship.name}</Text>
                <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
                  {STATUS_LABEL[item.championship.status] ?? item.championship.status}
                </Text>
              </View>
            </View>
          </Pressable>
        )}
      />
    </Screen>
  );
}
