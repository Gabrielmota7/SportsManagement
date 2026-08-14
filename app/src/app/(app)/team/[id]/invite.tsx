import { useState } from "react";
import { Share, Text, View } from "react-native";
import { Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { ChipSelect } from "@/components/ui/ChipSelect";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useCreateInviteLinkMutation } from "@/features/team/queries";

const APPROVAL_OPTIONS = [
  { value: "true", label: "Exigir aprovação" },
  { value: "false", label: "Entrar direto" },
];

const ROLE_OPTIONS = [
  { value: "ATHLETE", label: "Atleta" },
  { value: "ASSISTANT_COACH", label: "Comissão técnica" },
];

export default function TeamInviteScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const [requiresApproval, setRequiresApproval] = useState("true");
  const [roleGranted, setRoleGranted] = useState("ATHLETE");
  const createInvite = useCreateInviteLinkMutation(id);

  const generate = () =>
    createInvite.mutate({
      requiresApproval: requiresApproval === "true",
      roleGranted: roleGranted as "ATHLETE" | "ASSISTANT_COACH",
    });

  const share = async () => {
    if (!createInvite.data) return;
    await Share.share({ message: createInvite.data.deepLink });
  };

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Convidar atletas" }} />

      <ChipSelect label="Convidar como" options={ROLE_OPTIONS} value={roleGranted} onChange={setRoleGranted} />

      <ChipSelect
        label="Entrada no time"
        options={APPROVAL_OPTIONS}
        value={requiresApproval}
        onChange={setRequiresApproval}
      />

      {createInvite.isError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>
          {messageForError(createInvite.error)}
        </Text>
      ) : null}

      <Button label="Gerar link de convite" onPress={generate} loading={createInvite.isPending} />

      {createInvite.data ? (
        <View style={{ marginTop: 24, gap: 12 }}>
          <View style={{ backgroundColor: theme.colors.surface, borderRadius: theme.radii.md, padding: 14, gap: 8 }}>
            <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>Link gerado</Text>
            <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]} selectable>
              {createInvite.data.deepLink}
            </Text>
            <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
              {createInvite.data.roleGranted === "ASSISTANT_COACH" ? "Comissão técnica" : "Atleta"} · expira em{" "}
              {new Date(createInvite.data.expiresAt).toLocaleDateString("pt-BR")}
              {createInvite.data.requiresApproval ? " · exige aprovação do técnico" : " · entrada automática"}
            </Text>
          </View>
          <Button label="Compartilhar" onPress={share} />
        </View>
      ) : null}
    </Screen>
  );
}
