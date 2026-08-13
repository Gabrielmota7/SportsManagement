import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Text, View } from "react-native";
import { router } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useSetNicknameMutation } from "@/features/auth/queries";
import { nicknameSchema, type NicknameFormValues } from "@/features/auth/schemas";

/**
 * Apelido só pode ser definido uma vez (409 NICKNAME_ALREADY_SET). Por isso
 * a UI tem uma etapa de confirmação separada em vez de salvar no primeiro
 * toque (ver FRONTEND_PLAN.md, item 8).
 */
export default function NicknameScreen() {
  const theme = useTheme();
  const setNickname = useSetNicknameMutation();
  const [formError, setFormError] = useState<string | null>(null);
  const [pendingValue, setPendingValue] = useState<string | null>(null);

  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<NicknameFormValues>({
    resolver: zodResolver(nicknameSchema),
    defaultValues: { nickname: "" },
  });

  const onSubmit = handleSubmit((values) => {
    setFormError(null);
    setPendingValue(values.nickname);
  });

  const onConfirm = () => {
    if (!pendingValue) return;
    setNickname.mutate(
      { nickname: pendingValue },
      {
        onSuccess: () => router.back(),
        onError: (error) => {
          setFormError(messageForError(error));
          setPendingValue(null);
        },
      }
    );
  };

  if (pendingValue) {
    return (
      <Screen>
        <View style={{ marginTop: 24, gap: 16 }}>
          <Text style={[theme.typography.heading, { color: theme.colors.text }]}>Confirmar apelido</Text>
          <Text style={[theme.typography.body, { color: theme.colors.text }]}>
            Seu apelido será <Text style={{ fontWeight: "700" }}>@{pendingValue}</Text>.
          </Text>
          <Text style={[theme.typography.body, { color: theme.colors.danger }]}>
            Essa escolha é definitiva — não será possível trocar depois.
          </Text>
          <Button label="Confirmar apelido" onPress={onConfirm} loading={setNickname.isPending} />
          <Button label="Voltar e editar" variant="secondary" onPress={() => setPendingValue(null)} />
        </View>
      </Screen>
    );
  }

  return (
    <Screen scroll>
      <View style={{ marginTop: 8, marginBottom: 24 }}>
        <Text style={[theme.typography.body, { color: theme.colors.textMuted }]}>
          Letras, números, ponto e underscore. De 3 a 24 caracteres.
        </Text>
      </View>

      <Controller
        control={control}
        name="nickname"
        render={({ field }) => (
          <TextField
            label="Apelido"
            autoCapitalize="none"
            value={field.value}
            onChangeText={field.onChange}
            error={errors.nickname?.message}
          />
        )}
      />

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
      ) : null}

      <Button label="Continuar" onPress={onSubmit} />
    </Screen>
  );
}
