import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useCreateMatchMutation } from "@/features/match/queries";
import { createMatchSchema, type CreateMatchFormValues } from "@/features/match/schemas";

export default function CreateMatchScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const createMatch = useCreateMatchMutation(id);
  const [formError, setFormError] = useState<string | null>(null);

  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<CreateMatchFormValues>({
    resolver: zodResolver(createMatchSchema),
    defaultValues: { awayTeamName: "", date: "", time: "", location: "" },
  });

  const onSubmit = handleSubmit((values) => {
    setFormError(null);
    createMatch.mutate(
      {
        awayTeamName: values.awayTeamName,
        scheduledAt: new Date(`${values.date}T${values.time}:00`).toISOString(),
        location: values.location || undefined,
      },
      {
        onSuccess: (match) => router.replace(`/match/${match.id}`),
        onError: (error) => setFormError(messageForError(error)),
      }
    );
  });

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Criar partida" }} />

      <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginBottom: 16 }]}>
        Adversário avulso — desafiar um time já cadastrado no app chega numa fatia futura.
      </Text>

      <Controller
        control={control}
        name="awayTeamName"
        render={({ field }) => (
          <TextField label="Time adversário" value={field.value} onChangeText={field.onChange} error={errors.awayTeamName?.message} />
        )}
      />
      <Controller
        control={control}
        name="date"
        render={({ field }) => (
          <TextField label="Data (AAAA-MM-DD)" placeholder="2026-09-01" value={field.value} onChangeText={field.onChange} error={errors.date?.message} />
        )}
      />
      <Controller
        control={control}
        name="time"
        render={({ field }) => (
          <TextField label="Hora (HH:MM)" placeholder="15:00" value={field.value} onChangeText={field.onChange} error={errors.time?.message} />
        )}
      />
      <Controller
        control={control}
        name="location"
        render={({ field }) => (
          <TextField label="Local (opcional)" value={field.value} onChangeText={field.onChange} error={errors.location?.message} />
        )}
      />

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
      ) : null}

      <View style={{ marginTop: 8 }}>
        <Button label="Criar partida" onPress={onSubmit} loading={createMatch.isPending} />
      </View>
    </Screen>
  );
}
