import { ActivityIndicator, ScrollView, Text, View } from "react-native";
import { Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { EmptyState } from "@/components/ui/EmptyState";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useStandingsQuery } from "@/features/championship/queries";
import type { StandingRowDto } from "@/features/championship/types";

const GROUP_LETTER = ["A", "B", "C", "D", "E", "F", "G", "H"];

function Cell({ children, width, strong }: { children: React.ReactNode; width: number; strong?: boolean }) {
  const theme = useTheme();
  return (
    <Text
      style={[
        strong ? theme.typography.bodyStrong : theme.typography.caption,
        { color: theme.colors.text, width, textAlign: "center" },
      ]}
    >
      {children}
    </Text>
  );
}

function StandingsTable({ rows }: { rows: StandingRowDto[] }) {
  const theme = useTheme();
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginBottom: 20 }}>
      <View>
        <View style={{ flexDirection: "row", marginBottom: 6 }}>
          <Cell width={140}>Time</Cell>
          <Cell width={32}>J</Cell>
          <Cell width={32}>V</Cell>
          <Cell width={32}>E</Cell>
          <Cell width={32}>D</Cell>
          <Cell width={40}>SG</Cell>
          <Cell width={40}>Pts</Cell>
        </View>
        {rows.map((row, index) => (
          <View
            key={row.teamId}
            style={{
              flexDirection: "row",
              alignItems: "center",
              backgroundColor: theme.colors.surface,
              borderRadius: theme.radii.sm,
              paddingVertical: 8,
              marginBottom: 4,
            }}
          >
            <Text style={[theme.typography.caption, { color: theme.colors.text, width: 140 }]} numberOfLines={1}>
              {index + 1}º {row.teamName}
            </Text>
            <Cell width={32}>{row.played}</Cell>
            <Cell width={32}>{row.won}</Cell>
            <Cell width={32}>{row.drawn}</Cell>
            <Cell width={32}>{row.lost}</Cell>
            <Cell width={40}>{row.goalDiff}</Cell>
            <Cell width={40} strong>
              {row.points}
            </Cell>
          </View>
        ))}
      </View>
    </ScrollView>
  );
}

export default function StandingsScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const standings = useStandingsQuery(id);

  if (standings.isLoading) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Classificação" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  if (standings.isError) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Classificação" }} />
        <Text style={[theme.typography.body, { color: theme.colors.danger }]}>{messageForError(standings.error)}</Text>
      </Screen>
    );
  }

  const groups = standings.data ?? [];
  const hasMultipleGroups = groups.length > 1;

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Classificação" }} />
      {groups.every((g) => g.rows.length === 0) ? (
        <EmptyState title="Ainda sem classificação" description="A tabela aparece aqui depois que o sorteio for feito." />
      ) : (
        groups.map((group) => (
          <View key={group.groupIndex}>
            {hasMultipleGroups ? (
              <Text style={[theme.typography.label, { color: theme.colors.textMuted, marginBottom: 8, textTransform: "uppercase" }]}>
                Grupo {GROUP_LETTER[group.groupIndex] ?? group.groupIndex + 1}
              </Text>
            ) : null}
            <StandingsTable rows={group.rows} />
          </View>
        ))
      )}
    </Screen>
  );
}
