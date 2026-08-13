import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { Text, View } from "react-native";
import { router } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { authApi } from "@/features/auth/api";
import { forgotPasswordSchema, type ForgotPasswordFormValues } from "@/features/auth/schemas";

export default function ForgotPasswordScreen() {
  const theme = useTheme();
  const [formError, setFormError] = useState<string | null>(null);
  const [sent, setSent] = useState(false);

  const requestReset = useMutation({
    mutationFn: (email: string) => authApi.requestPasswordReset(email),
    onSuccess: () => setSent(true),
    onError: (error) => setFormError(messageForError(error)),
  });

  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<ForgotPasswordFormValues>({
    resolver: zodResolver(forgotPasswordSchema),
    defaultValues: { email: "" },
  });

  const onSubmit = handleSubmit((values) => {
    setFormError(null);
    requestReset.mutate(values.email);
  });

  return (
    <Screen scroll>
      <View style={{ marginTop: 48, marginBottom: 32 }}>
        <Text style={[theme.typography.title, { color: theme.colors.text }]}>Recuperar senha</Text>
      </View>

      {sent ? (
        <Text style={[theme.typography.body, { color: theme.colors.text, marginBottom: 24 }]}>
          Se o email existir, enviamos as instruções de recuperação. Confira sua caixa de entrada.
        </Text>
      ) : (
        <>
          <Controller
            control={control}
            name="email"
            render={({ field }) => (
              <TextField
                label="Email"
                autoCapitalize="none"
                keyboardType="email-address"
                value={field.value}
                onChangeText={field.onChange}
                error={errors.email?.message}
              />
            )}
          />
          {formError ? (
            <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
          ) : null}
          <Button label="Enviar instruções" onPress={onSubmit} loading={requestReset.isPending} />
        </>
      )}

      <View style={{ marginTop: 16, alignItems: "center" }}>
        <Text style={[theme.typography.caption, { color: theme.colors.primary }]} onPress={() => router.back()}>
          Voltar para o login
        </Text>
      </View>
    </Screen>
  );
}
