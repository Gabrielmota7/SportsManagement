import { useEffect, useMemo, useState } from "react";
import { ActivityIndicator, ScrollView, Text, View } from "react-native";
import { Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { TextField } from "@/components/ui/TextField";
import { Avatar } from "@/components/ui/Avatar";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { formatTimeRemaining } from "@/lib/time/countdown";
import { useSessionStore } from "@/lib/session/store";
import { useMatchDetailQuery } from "@/features/match/queries";
import { useTeamDetailQuery } from "@/features/team/queries";
import { useCastVoteMutation, useRatingsQuery } from "@/features/voting/queries";

export default function VotesScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const userId = useSessionStore((s) => s.user?.id);
  const matchDetail = useMatchDetailQuery(id);
  const ratings = useRatingsQuery(id);
  const [, forceTick] = useState(0);

  useEffect(() => {
    const interval = setInterval(() => forceTick((n) => n + 1), 60_000);
    return () => clearInterval(interval);
  }, []);

  const match = matchDetail.data?.match;
  const participants = matchDetail.data?.participants ?? [];
  const ownParticipant = useMemo(() => participants.find((p) => p.userId === userId), [participants, userId]);
  // Ausencia so bloqueia quem votaria como ATLETA — comissao tecnica vota
  // como COACH independente da propria escalacao (mesma regra do backend,
  // VotingService.resolveVoterRoleAndWeight).
  const ownTeamDetail = useTeamDetailQuery(ownParticipant?.teamId ?? "");
  const viewerIsStaff = ownTeamDetail.data?.viewerRole === "HEAD_COACH" || ownTeamDetail.data?.viewerRole === "ASSISTANT_COACH";
  const viewerCannotVote = ownParticipant?.lineupRole === "ABSENT" && !viewerIsStaff;

  const eligible = useMemo(
    () => participants.filter((p) => p.userId !== userId && p.lineupRole !== "ABSENT"),
    [participants, userId]
  );
  const ratingByUser = useMemo(() => new Map((ratings.data ?? []).map((r) => [r.userId, r])), [ratings.data]);

  const votingOpen = match?.votingStatus === "OPEN" && !viewerCannotVote;

  if (matchDetail.isLoading || !match) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Avaliação" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Avaliação" }} />

      {viewerCannotVote ? (
        <View style={{ backgroundColor: theme.colors.surfaceAlt, borderRadius: theme.radii.md, padding: 12, marginBottom: 16 }}>
          <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>
            Você não participou desta partida, então não pode avaliar.
          </Text>
        </View>
      ) : match.votingStatus === "OPEN" && match.votingClosesAt ? (
        <View style={{ backgroundColor: theme.colors.surfaceAlt, borderRadius: theme.radii.md, padding: 12, marginBottom: 16 }}>
          <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>
            Faltam {formatTimeRemaining(match.votingClosesAt)} pra fechar a janela de avaliação
          </Text>
        </View>
      ) : (
        <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginBottom: 16 }]}>
          A janela de avaliação desta partida já fechou.
        </Text>
      )}

      <ScrollView showsVerticalScrollIndicator={false}>
        {eligible.map((p) => (
          <VoteRow
            key={p.userId}
            matchId={id}
            userId={p.userId}
            displayName={p.displayName}
            votingOpen={votingOpen}
            summary={ratingByUser.get(p.userId)}
          />
        ))}
      </ScrollView>
    </Screen>
  );
}

function VoteRow({
  matchId,
  userId,
  displayName,
  votingOpen,
  summary,
}: {
  matchId: string;
  userId: string;
  displayName: string;
  votingOpen: boolean;
  summary?: { peerAvg: number | null; peerVoteCount: number; quorumReached: boolean; weightedAvg: number | null };
}) {
  const theme = useTheme();
  const [score, setScore] = useState("");
  const [rowError, setRowError] = useState<string | null>(null);
  const [sent, setSent] = useState(false);
  const castVote = useCastVoteMutation(matchId);

  const onVote = () => {
    const value = Number(score.replace(",", "."));
    if (!Number.isFinite(value) || value < 1 || value > 10) {
      setRowError("Nota de 1 a 10.");
      return;
    }
    setRowError(null);
    castVote.mutate(
      { targetUserId: userId, score: value },
      {
        onSuccess: () => setSent(true),
        onError: (error) => setRowError(messageForError(error)),
      }
    );
  };

  return (
    <View style={{ backgroundColor: theme.colors.surface, borderRadius: theme.radii.md, padding: 12, marginBottom: 10, gap: 10 }}>
      <View style={{ flexDirection: "row", alignItems: "center", gap: 10 }}>
        <Avatar id={userId} name={displayName} size={32} />
        <View style={{ flex: 1 }}>
          <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{displayName}</Text>
          <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
            {summary?.quorumReached
              ? `Média dos colegas: ${summary.peerAvg?.toFixed(2)}`
              : `Aguardando mais avaliações de colegas (${summary?.peerVoteCount ?? 0} até agora)`}
          </Text>
        </View>
      </View>

      {votingOpen && !sent ? (
        <View style={{ flexDirection: "row", gap: 8, alignItems: "flex-end" }}>
          <View style={{ flex: 1 }}>
            <TextField label="Nota (1-10)" keyboardType="numeric" value={score} onChangeText={setScore} error={rowError ?? undefined} />
          </View>
          <View style={{ marginBottom: 14 }}>
            <Button label="Votar" onPress={onVote} loading={castVote.isPending} />
          </View>
        </View>
      ) : sent ? (
        <Text style={{ color: theme.colors.success, fontSize: 13 }}>Avaliação enviada.</Text>
      ) : null}
    </View>
  );
}
