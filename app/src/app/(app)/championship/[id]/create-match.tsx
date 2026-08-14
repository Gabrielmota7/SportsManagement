import { useState } from "react";
import { ActivityIndicator, Text } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { ChipSelect } from "@/components/ui/ChipSelect";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useChampionshipDetailQuery, useCreateChampionshipMatchMutation } from "@/features/championship/queries";

export default function CreateChampionshipMatchScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const detail = useChampionshipDetailQuery(id);
  const createMatch = useCreateChampionshipMatchMutation(id);

  const [homeTeamId, setHomeTeamId] = useState<string | null>(null);
  const [awayTeamId, setAwayTeamId] = useState<string | null>(null);
  const [date, setDate] = useState("");
  const [time, setTime] = useState("");
  const [location, setLocation] = useState("");
  const [formError, setFormError] = useState<string | null>(null);

  if (detail.isLoading || !detail.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Criar partida" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  const acceptedTeams = detail.data.teams.filter((t) => t.status === "ACCEPTED");
  const teamOptions = acceptedTeams.map((t) => ({ value: t.teamId, label: t.teamName }));

  const onSubmit = () => {
    setFormError(null);
    if (!homeTeamId || !awayTeamId) {
      setFormError("Escolha os dois times.");
      return;
    }
    if (homeTeamId === awayTeamId) {
      setFormError("Os times precisam ser diferentes.");
      return;
    }
    if (!/^\d{4}-\d{2}-\d{2}$/.test(date) || !/^\d{2}:\d{2}$/.test(time)) {
      setFormError("Informe data (AAAA-MM-DD) e hora (HH:MM) válidas.");
      return;
    }
    const scheduledAt = new Date(`${date}T${time}:00`);
    if (scheduledAt.getTime() <= Date.now()) {
      setFormError("A partida precisa ser marcada para uma data futura.");
      return;
    }

    createMatch.mutate(
      { homeTeamId, awayTeamId, scheduledAt: scheduledAt.toISOString(), location: location || undefined },
      {
        onSuccess: (match) => router.replace(`/match/${match.id}`),
        onError: (error) => setFormError(messageForError(error)),
      }
    );
  };

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Criar partida" }} />

      <ChipSelect label="Mandante" options={teamOptions} value={homeTeamId} onChange={setHomeTeamId} />
      <ChipSelect label="Visitante" options={teamOptions} value={awayTeamId} onChange={setAwayTeamId} />

      <TextField label="Data (AAAA-MM-DD)" placeholder="2026-09-01" value={date} onChangeText={setDate} />
      <TextField label="Hora (HH:MM)" placeholder="15:00" value={time} onChangeText={setTime} />
      <TextField label="Local (opcional)" value={location} onChangeText={setLocation} />

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
      ) : null}

      <Button label="Criar partida" onPress={onSubmit} loading={createMatch.isPending} />
    </Screen>
  );
}
