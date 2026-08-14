import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Text, View } from "react-native";
import { router, Stack } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { ChipSelect } from "@/components/ui/ChipSelect";
import { SegmentedControl } from "@/components/ui/SegmentedControl";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useSportsQuery } from "@/features/catalog/queries";
import { useCreateChampionshipMutation } from "@/features/championship/queries";
import { createChampionshipSchema, type CreateChampionshipFormValues } from "@/features/championship/schemas";
import type { ChampionshipFormat } from "@/features/championship/types";

const FORMAT_OPTIONS = [
  { value: "LEAGUE", label: "Liga (todos x todos)" },
  { value: "KNOCKOUT", label: "Mata-mata" },
  { value: "GROUP_KNOCKOUT", label: "Grupos + mata-mata" },
];

const BOOL_OPTIONS = [
  { value: "false", label: "Não" },
  { value: "true", label: "Sim" },
];

export default function CreateChampionshipScreen() {
  const theme = useTheme();
  const sports = useSportsQuery();
  const createChampionship = useCreateChampionshipMutation();
  const [formError, setFormError] = useState<string | null>(null);

  const {
    control,
    handleSubmit,
    watch,
    setValue,
    formState: { errors },
  } = useForm<CreateChampionshipFormValues>({
    resolver: zodResolver(createChampionshipSchema),
    defaultValues: {
      name: "",
      sportCode: "",
      format: "LEAGUE",
      minRosterSize: "",
      maxRosterSize: "",
      doubleRoundRobin: false,
      autoStartKnockoutPhase: true,
      thirdPlaceMatch: false,
    },
  });

  const format = watch("format") as ChampionshipFormat;
  const showDoubleRoundRobin = format === "LEAGUE" || format === "GROUP_KNOCKOUT";
  const showAutoStartKnockout = format === "GROUP_KNOCKOUT";
  const showThirdPlaceMatch = format === "KNOCKOUT" || format === "GROUP_KNOCKOUT";

  const onSubmit = handleSubmit((values) => {
    setFormError(null);
    createChampionship.mutate(
      {
        name: values.name,
        sportCode: values.sportCode,
        format: values.format,
        minRosterSize: Number(values.minRosterSize),
        maxRosterSize: Number(values.maxRosterSize),
        doubleRoundRobin: showDoubleRoundRobin ? values.doubleRoundRobin : undefined,
        autoStartKnockoutPhase: showAutoStartKnockout ? values.autoStartKnockoutPhase : undefined,
        thirdPlaceMatch: showThirdPlaceMatch ? values.thirdPlaceMatch : undefined,
      },
      {
        onSuccess: (championship) => router.replace(`/championship/${championship.id}`),
        onError: (error) => setFormError(messageForError(error)),
      }
    );
  });

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Criar campeonato" }} />

      <Controller
        control={control}
        name="name"
        render={({ field }) => (
          <TextField label="Nome do campeonato" value={field.value} onChangeText={field.onChange} error={errors.name?.message} />
        )}
      />

      <ChipSelect
        label="Esporte"
        options={(sports.data ?? []).map((s) => ({ value: s.code, label: s.name }))}
        value={watch("sportCode") || null}
        onChange={(v) => setValue("sportCode", v, { shouldValidate: true })}
      />
      {errors.sportCode ? (
        <Text style={{ color: theme.colors.danger, fontSize: 12, marginTop: -8, marginBottom: 12 }}>
          {errors.sportCode.message}
        </Text>
      ) : null}

      <ChipSelect
        label="Formato"
        options={FORMAT_OPTIONS}
        value={format}
        onChange={(v) => setValue("format", v as ChampionshipFormat)}
      />

      <Controller
        control={control}
        name="minRosterSize"
        render={({ field }) => (
          <TextField
            label="Elenco mínimo"
            keyboardType="number-pad"
            value={field.value}
            onChangeText={field.onChange}
            error={errors.minRosterSize?.message}
          />
        )}
      />
      <Controller
        control={control}
        name="maxRosterSize"
        render={({ field }) => (
          <TextField
            label="Elenco máximo"
            keyboardType="number-pad"
            value={field.value}
            onChangeText={field.onChange}
            error={errors.maxRosterSize?.message}
          />
        )}
      />

      {showDoubleRoundRobin ? (
        <View style={{ marginBottom: 14, gap: 6 }}>
          <Text style={[theme.typography.caption, { color: theme.colors.textMuted, fontWeight: "600" }]}>
            Turno e returno
          </Text>
          <SegmentedControl
            options={BOOL_OPTIONS}
            value={String(watch("doubleRoundRobin"))}
            onChange={(v) => setValue("doubleRoundRobin", v === "true")}
          />
        </View>
      ) : null}

      {showAutoStartKnockout ? (
        <View style={{ marginBottom: 14, gap: 6 }}>
          <Text style={[theme.typography.caption, { color: theme.colors.textMuted, fontWeight: "600" }]}>
            Iniciar mata-mata automaticamente ao fim dos grupos
          </Text>
          <SegmentedControl
            options={BOOL_OPTIONS}
            value={String(watch("autoStartKnockoutPhase"))}
            onChange={(v) => setValue("autoStartKnockoutPhase", v === "true")}
          />
        </View>
      ) : null}

      {showThirdPlaceMatch ? (
        <View style={{ marginBottom: 14, gap: 6 }}>
          <Text style={[theme.typography.caption, { color: theme.colors.textMuted, fontWeight: "600" }]}>
            Disputa de 3º lugar
          </Text>
          <SegmentedControl
            options={BOOL_OPTIONS}
            value={String(watch("thirdPlaceMatch"))}
            onChange={(v) => setValue("thirdPlaceMatch", v === "true")}
          />
        </View>
      ) : null}

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
      ) : null}

      <View style={{ marginTop: 8 }}>
        <Button label="Criar campeonato" onPress={onSubmit} loading={createChampionship.isPending} />
      </View>
    </Screen>
  );
}
