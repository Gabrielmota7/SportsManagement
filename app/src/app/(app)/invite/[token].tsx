import { useState } from "react";
import { ActivityIndicator, Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { Avatar } from "@/components/ui/Avatar";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useInvitePreviewQuery, useJoinTeamMutation } from "@/features/team/queries";

/**
 * Landing do deep link sportsapp://invite/{token}. Só funciona autenticado —
 * se abrir deslogado, o guard da raiz manda pro login e o token se perde
 * (fora de escopo desta fatia, ver docs/FRONTEND_PLAN.md).
 */
export default function InviteLandingScreen() {
  const theme = useTheme();
  const { token } = useLocalSearchParams<{ token: string }>();
  const preview = useInvitePreviewQuery(token);
  const [joinError, setJoinError] = useState<string | null>(null);
  const join = useJoinTeamMutation(preview.data?.teamId ?? "");

  const onJoin = () => {
    setJoinError(null);
    join.mutate(
      { inviteToken: token },
      {
        onSuccess: (result) => {
          router.replace(`/team/${result.teamId}`);
        },
        onError: (error) => setJoinError(messageForError(error)),
      }
    );
  };

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Convite" }} />

      {preview.isLoading ? (
        <ActivityIndicator color={theme.colors.primary} />
      ) : preview.isError ? (
        <Text style={[theme.typography.body, { color: theme.colors.danger }]}>{messageForError(preview.error)}</Text>
      ) : preview.data ? (
        <View style={{ alignItems: "center", marginTop: 32, gap: 16 }}>
          <Avatar id={preview.data.teamId} name={preview.data.teamName} size={80} />
          <Text style={[theme.typography.heading, { color: theme.colors.text, textAlign: "center" }]}>
            Entrar em {preview.data.teamName}?
          </Text>
          <Text style={[theme.typography.body, { color: theme.colors.textMuted, textAlign: "center" }]}>
            Você entrará como {preview.data.roleGranted === "ASSISTANT_COACH" ? "comissão técnica" : "atleta"}.{" "}
            {preview.data.requiresApproval
              ? "Sua entrada precisará ser aprovada pelo técnico."
              : "Você entra imediatamente no time."}
          </Text>

          {joinError ? <Text style={{ color: theme.colors.danger, fontSize: 13 }}>{joinError}</Text> : null}

          <View style={{ width: "100%", marginTop: 8 }}>
            <Button label="Entrar no time" onPress={onJoin} loading={join.isPending} />
          </View>
        </View>
      ) : null}
    </Screen>
  );
}
