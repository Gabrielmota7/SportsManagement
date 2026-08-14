import { ActivityIndicator, Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { Avatar } from "@/components/ui/Avatar";
import { useTheme } from "@/lib/design/theme";
import { useTeamDetailQuery } from "@/features/team/queries";

const CATEGORY_LABEL: Record<string, string> = {
  ADULT: "Adulto",
  MASTER_40: "Master 40+",
  SUB_17: "Sub-17",
  SUB_20: "Sub-20",
};

export default function TeamOverviewScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const detail = useTeamDetailQuery(id);

  if (detail.isLoading || !detail.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Time" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  const { team, memberCount, viewerRole, pendingCount } = detail.data;
  const isStaff = viewerRole === "HEAD_COACH" || viewerRole === "ASSISTANT_COACH";

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: team.name }} />

      <View style={{ alignItems: "center", marginTop: 16, marginBottom: 24, gap: 10 }}>
        <Avatar id={team.id} name={team.name} size={72} />
        <Text style={[theme.typography.heading, { color: theme.colors.text }]}>{team.name}</Text>
        <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
          {CATEGORY_LABEL[team.category] ?? team.category} · {memberCount} membro{memberCount === 1 ? "" : "s"}
          {team.city ? ` · ${team.city}` : ""}
        </Text>
      </View>

      {isStaff && pendingCount ? (
        <View style={{ marginBottom: 12 }}>
          <Button
            label={`Aprovações pendentes (${pendingCount})`}
            variant="secondary"
            onPress={() => router.push(`/team/${id}/roster`)}
          />
        </View>
      ) : null}

      <View style={{ gap: 10 }}>
        <Button label="Elenco" variant="secondary" onPress={() => router.push(`/team/${id}/roster`)} />
        <Button label="Partidas" variant="secondary" onPress={() => router.push(`/team/${id}/matches`)} />
        <Button label="Conquistas" variant="secondary" onPress={() => router.push(`/team/${id}/achievements`)} />

        {isStaff ? (
          <>
            <Button label="Convidar atletas" onPress={() => router.push(`/team/${id}/invite`)} />
            <Button label="Criar partida" onPress={() => router.push(`/team/${id}/create-match`)} />
            <Button
              label="Convites de campeonato"
              variant="secondary"
              onPress={() => router.push(`/team/${id}/championship-invites`)}
            />
          </>
        ) : null}
      </View>
    </Screen>
  );
}
