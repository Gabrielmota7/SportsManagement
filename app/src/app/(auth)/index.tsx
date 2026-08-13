import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Text, View } from "react-native";
import { Link } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useLoginMutation } from "@/features/auth/queries";
import { loginSchema, type LoginFormValues } from "@/features/auth/schemas";

export default function LoginScreen() {
  const theme = useTheme();
  const login = useLoginMutation();
  const [formError, setFormError] = useState<string | null>(null);

  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: "", password: "" },
  });

  const onSubmit = handleSubmit((values) => {
    setFormError(null);
    login.mutate(values, { onError: (error) => setFormError(messageForError(error)) });
  });

  return (
    <Screen scroll>
      <View style={{ marginTop: 48, marginBottom: 32 }}>
        <Text style={[theme.typography.title, { color: theme.colors.text }]}>Entrar</Text>
        <Text style={[theme.typography.body, { color: theme.colors.textMuted, marginTop: 4 }]}>
          Gerencie seus times e campeonatos.
        </Text>
      </View>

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

      <Button label="Entrar" onPress={onSubmit} loading={login.isPending} />

      <View style={{ marginTop: 16, alignItems: "center", gap: 8 }}>
        <Link href="/forgot-password">
          <Text style={[theme.typography.caption, { color: theme.colors.primary }]}>Esqueci minha senha</Text>
        </Link>
        <Link href="/register">
          <Text style={[theme.typography.caption, { color: theme.colors.primary }]}>Criar conta</Text>
        </Link>
      </View>
    </Screen>
  );
}
