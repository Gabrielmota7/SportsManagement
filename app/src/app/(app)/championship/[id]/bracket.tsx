import { useMemo } from "react";
import { ActivityIndicator, Pressable, ScrollView, Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { EmptyState } from "@/components/ui/EmptyState";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useBracketQuery } from "@/features/championship/queries";
import type { BracketEntryDto } from "@/features/championship/types";

function MatchCard({ entry, isBye }: { entry: BracketEntryDto; isBye: boolean }) {
  const theme = useTheme();
  const clickable = !!entry.matchId;
  return (
    <Pressable
      disabled={!clickable}
      onPress={() => entry.matchId && router.push(`/match/${entry.matchId}`)}
      style={{
        backgroundColor: theme.colors.surface,
        borderRadius: theme.radii.md,
        padding: 10,
        marginBottom: 24,
        width: 180,
        opacity: clickable ? 1 : 0.7,
      }}
    >
      <Text style={[theme.typography.body, { color: theme.colors.text }]} numberOfLines={1}>
        {entry.homeTeamName ?? (isBye ? "(bye)" : "A definir")}
      </Text>
      <Text style={[theme.typography.body, { color: theme.colors.text }]} numberOfLines={1}>
        {entry.awayTeamName ?? (isBye ? "(bye)" : "A definir")}
      </Text>
    </Pressable>
  );
}

export default function BracketScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const bracket = useBracketQuery(id);

  const rounds = useMemo(() => {
    if (!bracket.data) return [];
    const byRound = new Map<number, BracketEntryDto[]>();
    for (const entry of bracket.data.entries) {
      if (entry.round === bracket.data.totalRounds && entry.position === 1) continue; // disputa de 3º lugar, à parte
      const list = byRound.get(entry.round) ?? [];
      list.push(entry);
      byRound.set(entry.round, list);
    }
    return Array.from(byRound.entries())
      .sort(([a], [b]) => a - b)
      .map(([round, entries]) => ({ round, entries: entries.sort((a, b) => a.position - b.position) }));
  }, [bracket.data]);

  const thirdPlaceEntry = bracket.data?.entries.find(
    (e) => e.round === bracket.data!.totalRounds && e.position === 1
  );

  if (bracket.isLoading) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Chaveamento" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  if (bracket.isError) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Chaveamento" }} />
        <Text style={[theme.typography.body, { color: theme.colors.danger }]}>{messageForError(bracket.error)}</Text>
      </Screen>
    );
  }

  if (rounds.length === 0) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Chaveamento" }} />
        <EmptyState title="Ainda sem chaveamento" description="O chaveamento aparece aqui depois do sorteio." />
      </Screen>
    );
  }

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Chaveamento" }} />
      <ScrollView horizontal showsHorizontalScrollIndicator={false}>
        <View style={{ flexDirection: "row", gap: 20, paddingVertical: 8 }}>
          {rounds.map(({ round, entries }) => (
            <View key={round} style={{ gap: 8 }}>
              <Text style={[theme.typography.label, { color: theme.colors.textMuted, textTransform: "uppercase" }]}>
                {round === rounds[rounds.length - 1].round ? "Final" : `Rodada ${round}`}
              </Text>
              {entries.map((entry) => (
                <MatchCard key={`${entry.round}-${entry.position}`} entry={entry} isBye={round === 1} />
              ))}
            </View>
          ))}
        </View>
      </ScrollView>

      {thirdPlaceEntry ? (
        <View style={{ marginTop: 16 }}>
          <Text style={[theme.typography.label, { color: theme.colors.textMuted, marginBottom: 8, textTransform: "uppercase" }]}>
            Disputa de 3º lugar
          </Text>
          <MatchCard entry={thirdPlaceEntry} isBye={false} />
        </View>
      ) : null}
    </Screen>
  );
}
