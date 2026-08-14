import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Text, View } from "react-native";
import { router, Stack } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { ChipSelect } from "@/components/ui/ChipSelect";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useSportsQuery, useAgeCategoriesQuery } from "@/features/catalog/queries";
import { useCreateTeamMutation } from "@/features/team/queries";
import { createTeamSchema, type CreateTeamFormValues } from "@/features/team/schemas";

const GENDER_OPTIONS = [
  { value: "MIXED", label: "Misto" },
  { value: "MALE", label: "Masculino" },
  { value: "FEMALE", label: "Feminino" },
];

export default function CreateTeamScreen() {
  const theme = useTheme();
  const sports = useSportsQuery();
  const categories = useAgeCategoriesQuery();
  const createTeam = useCreateTeamMutation();
  const [formError, setFormError] = useState<string | null>(null);

  const {
    control,
    handleSubmit,
    watch,
    setValue,
    formState: { errors },
  } = useForm<CreateTeamFormValues>({
    resolver: zodResolver(createTeamSchema),
    defaultValues: { name: "", sportCode: "", category: "", gender: "MIXED", city: "" },
  });

  const onSubmit = handleSubmit((values) => {
    setFormError(null);
    createTeam.mutate(
      { ...values, city: values.city || undefined },
      {
        onSuccess: (team) => router.replace(`/team/${team.id}`),
        onError: (error) => setFormError(messageForError(error)),
      }
    );
  });

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Criar time" }} />

      <Controller
        control={control}
        name="name"
        render={({ field }) => (
          <TextField label="Nome do time" value={field.value} onChangeText={field.onChange} error={errors.name?.message} />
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
        label="Categoria"
        options={(categories.data ?? []).map((c) => ({ value: c.code, label: c.label }))}
        value={watch("category") || null}
        onChange={(v) => setValue("category", v, { shouldValidate: true })}
      />
      {errors.category ? (
        <Text style={{ color: theme.colors.danger, fontSize: 12, marginTop: -8, marginBottom: 12 }}>
          {errors.category.message}
        </Text>
      ) : null}

      <ChipSelect
        label="Gênero"
        options={GENDER_OPTIONS}
        value={watch("gender")}
        onChange={(v) => setValue("gender", v as CreateTeamFormValues["gender"])}
      />

      <Controller
        control={control}
        name="city"
        render={({ field }) => (
          <TextField label="Cidade (opcional)" value={field.value} onChangeText={field.onChange} error={errors.city?.message} />
        )}
      />

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
      ) : null}

      <View style={{ marginTop: 8 }}>
        <Button label="Criar time" onPress={onSubmit} loading={createTeam.isPending} />
      </View>
    </Screen>
  );
}
