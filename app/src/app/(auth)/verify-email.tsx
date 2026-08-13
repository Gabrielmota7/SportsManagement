import { useEffect } from "react";
import { useMutation } from "@tanstack/react-query";
import { Text, View } from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { authApi } from "@/features/auth/api";

/** Alcançada via deep link do email de verificação (?token=...). */
export default function VerifyEmailScreen() {
  const theme = useTheme();
  const { token } = useLocalSearchParams<{ token?: string }>();

  const verify = useMutation({
    mutationFn: (t: string) => authApi.verifyEmail(t),
  });

  useEffect(() => {
    if (token) verify.mutate(token);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  return (
    <Screen>
      <View style={{ marginTop: 48, gap: 12 }}>
        <Text style={[theme.typography.title, { color: theme.colors.text }]}>Verificação de email</Text>

        {!token ? (
          <Text style={[theme.typography.body, { color: theme.colors.textMuted }]}>
            Abra o link enviado para o seu email para confirmar sua conta.
          </Text>
        ) : verify.isPending ? (
          <Text style={[theme.typography.body, { color: theme.colors.textMuted }]}>Confirmando...</Text>
        ) : verify.isSuccess ? (
          <Text style={[theme.typography.body, { color: theme.colors.success }]}>Email confirmado com sucesso.</Text>
        ) : verify.isError ? (
          <Text style={[theme.typography.body, { color: theme.colors.danger }]}>{messageForError(verify.error)}</Text>
        ) : null}

        <Button label="Ir para o login" onPress={() => router.replace("/")} />
      </View>
    </Screen>
  );
}
