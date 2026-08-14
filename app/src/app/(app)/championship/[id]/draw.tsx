import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { ActivityIndicator, Text } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useChampionshipDetailQuery, useTriggerDrawMutation } from "@/features/championship/queries";
import { triggerDrawSchema, type TriggerDrawFormValues } from "@/features/championship/schemas";

export default function DrawScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const detail = useChampionshipDetailQuery(id);
  const draw = useTriggerDrawMutation(id);
  const [formError, setFormError] = useState<string | null>(null);

  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<TriggerDrawFormValues>({
    resolver: zodResolver(triggerDrawSchema),
    defaultValues: { date: "", time: "", roundIntervalDays: "7", groupCount: "", qualifiersPerGroup: "" },
  });

  if (detail.isLoading || !detail.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Sortear" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  const isGroupKnockout = detail.data.championship.format === "GROUP_KNOCKOUT";

  const onSubmit = handleSubmit((values) => {
    setFormError(null);
    if (isGroupKnockout && (!values.groupCount || !values.qualifiersPerGroup)) {
      setFormError("Informe o número de grupos e de classificados por grupo.");
      return;
    }
    draw.mutate(
      {
        startDate: new Date(`${values.date}T${values.time}:00`).toISOString(),
        roundIntervalDays: Number(values.roundIntervalDays),
        groupCount: isGroupKnockout ? Number(values.groupCount) : undefined,
        qualifiersPerGroup: isGroupKnockout ? Number(values.qualifiersPerGroup) : undefined,
      },
      {
        onSuccess: () => router.replace(`/championship/${id}`),
        onError: (error) => setFormError(messageForError(error)),
      }
    );
  });

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Sortear" }} />

      <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginBottom: 16 }]}>
        O sorteio só pode ser feito uma vez. As datas das rodadas seguintes são calculadas a partir da primeira.
      </Text>

      <Controller
        control={control}
        name="date"
        render={({ field }) => (
          <TextField
            label="Data da 1ª rodada (AAAA-MM-DD)"
            placeholder="2026-09-01"
            value={field.value}
            onChangeText={field.onChange}
            error={errors.date?.message}
          />
        )}
      />
      <Controller
        control={control}
        name="time"
        render={({ field }) => (
          <TextField
            label="Hora (HH:MM)"
            placeholder="15:00"
            value={field.value}
            onChangeText={field.onChange}
            error={errors.time?.message}
          />
        )}
      />
      <Controller
        control={control}
        name="roundIntervalDays"
        render={({ field }) => (
          <TextField
            label="Intervalo entre rodadas (dias)"
            keyboardType="number-pad"
            value={field.value}
            onChangeText={field.onChange}
            error={errors.roundIntervalDays?.message}
          />
        )}
      />

      {isGroupKnockout ? (
        <>
          <Controller
            control={control}
            name="groupCount"
            render={({ field }) => (
              <TextField
                label="Número de grupos"
                keyboardType="number-pad"
                value={field.value}
                onChangeText={field.onChange}
                error={errors.groupCount?.message}
              />
            )}
          />
          <Controller
            control={control}
            name="qualifiersPerGroup"
            render={({ field }) => (
              <TextField
                label="Classificados por grupo"
                keyboardType="number-pad"
                value={field.value}
                onChangeText={field.onChange}
                error={errors.qualifiersPerGroup?.message}
              />
            )}
          />
        </>
      ) : null}

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
      ) : null}

      <Button label="Sortear" onPress={onSubmit} loading={draw.isPending} />
    </Screen>
  );
}
