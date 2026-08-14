import { ActivityIndicator, Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { Avatar } from "@/components/ui/Avatar";
import { useTheme } from "@/lib/design/theme";
import { formatTimeRemaining } from "@/lib/time/countdown";
import { useMatchDetailQuery } from "@/features/match/queries";

const STATUS_LABEL: Record<string, string> = {
  SCHEDULED: "Agendada",
  IN_PROGRESS: "Em andamento",
  FINISHED: "Encerrada",
  CANCELLED: "Cancelada",
};

const ROLE_LABEL: Record<string, string> = {
  STARTER: "Titular",
  BENCH: "Banco",
  ABSENT: "Ausente",
};

export default function MatchDetailScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const detail = useMatchDetailQuery(id);

  if (detail.isLoading || !detail.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Partida" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  const { match, participants } = detail.data;
  const isInsider = participants !== null;
  const canEditLineup = isInsider && match.status === "SCHEDULED";
  const canFinish = isInsider && (match.status === "SCHEDULED" || match.status === "IN_PROGRESS");
  const canVote = isInsider && match.status === "FINISHED" && match.votingStatus === "OPEN";

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Partida" }} />

      <View style={{ alignItems: "center", marginTop: 8, marginBottom: 24, gap: 6 }}>
        <Text style={[theme.typography.heading, { color: theme.colors.text, textAlign: "center" }]}>
          {match.homeTeamName} x {match.awayTeamName ?? "A definir"}
        </Text>
        {match.status === "FINISHED" ? (
          <Text style={[theme.typography.title, { color: theme.colors.text }]}>
            {match.homeScore} x {match.awayScore}
          </Text>
        ) : null}
        <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
          {new Date(match.scheduledAt).toLocaleString("pt-BR", {
            day: "2-digit",
            month: "2-digit",
            hour: "2-digit",
            minute: "2-digit",
          })}
          {match.location ? ` · ${match.location}` : ""} · {STATUS_LABEL[match.status] ?? match.status}
        </Text>
      </View>

      {canVote && match.votingClosesAt ? (
        <View style={{ backgroundColor: theme.colors.surfaceAlt, borderRadius: theme.radii.md, padding: 14, marginBottom: 16 }}>
          <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>Avaliação aberta</Text>
          <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginTop: 2 }]}>
            Faltam {formatTimeRemaining(match.votingClosesAt)} pra fechar a janela.
          </Text>
        </View>
      ) : null}

      <View style={{ gap: 10, marginBottom: 24 }}>
        {canEditLineup ? <Button label="Escalação" onPress={() => router.push(`/match/${id}/lineup`)} /> : null}
        {canFinish ? (
          <Button label="Finalizar partida" variant="secondary" onPress={() => router.push(`/match/${id}/finish`)} />
        ) : null}
        {match.status === "FINISHED" ? (
          <Button label={canVote ? "Avaliar partida" : "Ver notas"} onPress={() => router.push(`/match/${id}/votes`)} />
        ) : null}
        {isInsider && match.status === "FINISHED" ? (
          <Button label="Registrar estatística" variant="secondary" onPress={() => router.push(`/match/${id}/stats`)} />
        ) : null}
      </View>

      {participants && participants.length > 0 ? (
        <View>
          <Text style={[theme.typography.label, { color: theme.colors.textMuted, marginBottom: 10, textTransform: "uppercase" }]}>
            Escalação
          </Text>
          {participants.map((p) => (
            <View
              key={p.userId}
              style={{
                flexDirection: "row",
                alignItems: "center",
                gap: 12,
                backgroundColor: theme.colors.surface,
                borderRadius: theme.radii.md,
                padding: 12,
                marginBottom: 8,
              }}
            >
              <Avatar id={p.userId} name={p.displayName} size={32} />
              <View style={{ flex: 1 }}>
                <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{p.displayName}</Text>
                <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
                  {ROLE_LABEL[p.lineupRole] ?? p.lineupRole}
                  {p.jerseyNumber != null ? ` · #${p.jerseyNumber}` : ""}
                </Text>
              </View>
            </View>
          ))}
        </View>
      ) : null}
    </Screen>
  );
}
