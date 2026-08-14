import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { ActivityIndicator, Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { ApiError } from "@/lib/http/errors";
import { messageForError } from "@/lib/errors/messages";
import { useFinishMatchMutation, useMatchDetailQuery } from "@/features/match/queries";
import { finishMatchSchema, type FinishMatchFormValues } from "@/features/match/schemas";
import { scoreUnitLabel } from "@/features/match/labels";

export default function FinishMatchScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const matchDetail = useMatchDetailQuery(id);
  const finishMatch = useFinishMatchMutation(id);

  const [formError, setFormError] = useState<string | null>(null);
  const [needsWinner, setNeedsWinner] = useState(false);
  const [pendingScores, setPendingScores] = useState<{ homeScore: number; awayScore: number } | null>(null);

  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<FinishMatchFormValues>({
    resolver: zodResolver(finishMatchSchema),
    defaultValues: { homeScore: "", awayScore: "" },
  });

  const submitFinish = (homeScore: number, awayScore: number, winnerTeamId?: string) => {
    setFormError(null);
    finishMatch.mutate(
      { homeScore, awayScore, winnerTeamId },
      {
        onSuccess: () => router.back(),
        onError: (error) => {
          if (error instanceof ApiError && error.code === "WINNER_REQUIRED") {
            setPendingScores({ homeScore, awayScore });
            setNeedsWinner(true);
            return;
          }
          setFormError(messageForError(error));
        },
      }
    );
  };

  const onSubmit = handleSubmit((values) => submitFinish(Number(values.homeScore), Number(values.awayScore)));

  if (matchDetail.isLoading || !matchDetail.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Finalizar partida" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  const { match } = matchDetail.data;
  const unit = scoreUnitLabel(match.sportCode);

  if (needsWinner && pendingScores) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Quem venceu?" }} />
        <Text style={[theme.typography.body, { color: theme.colors.text, marginBottom: 20 }]}>
          Placar {pendingScores.homeScore} x {pendingScores.awayScore} empata — esta partida exige um vencedor.
        </Text>
        <View style={{ gap: 10 }}>
          <Button
            label={match.homeTeamName}
            onPress={() => submitFinish(pendingScores.homeScore, pendingScores.awayScore, match.homeTeamId)}
            loading={finishMatch.isPending}
          />
          {match.awayTeamId ? (
            <Button
              label={match.awayTeamName ?? "Adversário"}
              onPress={() => submitFinish(pendingScores.homeScore, pendingScores.awayScore, match.awayTeamId!)}
              loading={finishMatch.isPending}
            />
          ) : null}
        </View>
        {formError ? <Text style={{ color: theme.colors.danger, marginTop: 12 }}>{formError}</Text> : null}
      </Screen>
    );
  }

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Finalizar partida" }} />

      <Controller
        control={control}
        name="homeScore"
        render={({ field }) => (
          <TextField
            label={`${unit} ${match.homeTeamName}`}
            keyboardType="number-pad"
            value={field.value}
            onChangeText={field.onChange}
            error={errors.homeScore?.message}
          />
        )}
      />
      <Controller
        control={control}
        name="awayScore"
        render={({ field }) => (
          <TextField
            label={`${unit} ${match.awayTeamName ?? "adversário"}`}
            keyboardType="number-pad"
            value={field.value}
            onChangeText={field.onChange}
            error={errors.awayScore?.message}
          />
        )}
      />

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
      ) : null}

      <Button label="Finalizar" onPress={onSubmit} loading={finishMatch.isPending} />
    </Screen>
  );
}
