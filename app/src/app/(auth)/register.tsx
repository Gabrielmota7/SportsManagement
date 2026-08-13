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
import { useRegisterMutation } from "@/features/auth/queries";
import { registerSchema, type RegisterFormValues } from "@/features/auth/schemas";

export default function RegisterScreen() {
  const theme = useTheme();
  const register = useRegisterMutation();
  const [formError, setFormError] = useState<string | null>(null);

  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<RegisterFormValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: { displayName: "", email: "", password: "" },
  });

  const onSubmit = handleSubmit((values) => {
    setFormError(null);
    register.mutate(values, {
      onError: (error) => setFormError(messageForError(error)),
      // Sucesso: RootNavigator reage à mudança de status e leva pro onboarding sozinho.
    });
  });

  return (
    <Screen scroll>
      <View style={{ marginTop: 48, marginBottom: 32 }}>
        <Text style={[theme.typography.title, { color: theme.colors.text }]}>Criar conta</Text>
      </View>

      <Controller
        control={control}
        name="displayName"
        render={({ field }) => (
          <TextField label="Nome" value={field.value} onChangeText={field.onChange} error={errors.displayName?.message} />
        )}
      />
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
      <Controller
        control={control}
        name="password"
        render={({ field }) => (
          <TextField
            label="Senha"
            secureTextEntry
            value={field.value}
            onChangeText={field.onChange}
            error={errors.password?.message}
          />
        )}
      />

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
      ) : null}

      <Button label="Criar conta" onPress={onSubmit} loading={register.isPending} />

      <View style={{ marginTop: 16, alignItems: "center" }}>
        <Text style={[theme.typography.caption, { color: theme.colors.primary }]} onPress={() => router.back()}>
          Já tenho conta
        </Text>
      </View>
    </Screen>
  );
}
