import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Text, View } from "react-native";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { ChipSelect } from "@/components/ui/ChipSelect";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useOnboardingMutation } from "@/features/auth/queries";
import { useOnboardingDraftStore } from "@/features/auth/onboardingDraft";
import { birthDateSchema, type BirthDateFormValues } from "@/features/auth/schemas";

const GENDER_OPTIONS = [
  { value: "MALE", label: "Masculino" },
  { value: "FEMALE", label: "Feminino" },
];

/**
 * Última etapa: ao salvar, o backend marca onboardingCompleted=true e o
 * RootNavigator troca de stack sozinho (guard reativo) — não há navegação
 * manual daqui pra frente.
 */
export default function BirthDateScreen() {
  const theme = useTheme();
  const draft = useOnboardingDraftStore();
  const onboarding = useOnboardingMutation();
  const [formError, setFormError] = useState<string | null>(null);

  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<BirthDateFormValues>({
    resolver: zodResolver(birthDateSchema),
    defaultValues: { birthDate: "" },
  });

  const onSubmit = handleSubmit((values) => {
    setFormError(null);
    if (!draft.gender) {
      setFormError("Escolha seu gênero.");
      return;
    }
    onboarding.mutate(
      {
        isCoach: draft.isCoach,
        isAthlete: draft.isAthlete,
        birthDate: values.birthDate,
        gender: draft.gender,
        profileVisibilityPrivate: draft.profileVisibilityPrivate,
      },
      { onError: (error) => setFormError(messageForError(error)) }
    );
  });

  return (
    <Screen scroll>
      <View style={{ marginTop: 48, marginBottom: 32 }}>
        <Text style={[theme.typography.title, { color: theme.colors.text }]}>Data de nascimento</Text>
        <Text style={[theme.typography.body, { color: theme.colors.textMuted, marginTop: 4 }]}>
          É preciso ter 16 anos ou mais para usar o app.
        </Text>
      </View>

      <Controller
        control={control}
        name="birthDate"
        render={({ field }) => (
          <TextField
            label="Nascimento (AAAA-MM-DD)"
            placeholder="2005-03-20"
            keyboardType="numbers-and-punctuation"
            value={field.value}
            onChangeText={field.onChange}
            error={errors.birthDate?.message}
          />
        )}
      />

      <ChipSelect label="Gênero" options={GENDER_OPTIONS} value={draft.gender ?? null} onChange={(v) => draft.setGender(v as "MALE" | "FEMALE")} />

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
      ) : null}

      <Button label="Continuar" onPress={onSubmit} loading={onboarding.isPending} />
    </Screen>
  );
}
