import { useState } from "react";
import { Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useRespondToChampionshipInviteMutation } from "@/features/championship/queries";
import { useTeamChampionshipInvitesQuery } from "@/features/team/queries";

export default function TeamChampionshipInvitesScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const invites = useTeamChampionshipInvitesQuery(id);
  const respond = useRespondToChampionshipInviteMutation(id);
  const [rowError, setRowError] = useState<{ championshipId: string; message: string } | null>(null);

  const onRespond = (championshipId: string, accept: boolean) => {
    setRowError(null);
    respond.mutate(
      { championshipId, accept },
      {
        onSuccess: () => {
          if (accept) router.push(`/championship/${championshipId}`);
        },
        onError: (error) => setRowError({ championshipId, message: messageForError(error) }),
      }
    );
  };

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Convites de campeonato" }} />
      {(invites.data ?? []).length === 0 ? (
        <EmptyState title="Nenhum convite pendente" description="Convites de campeonato pra este time aparecem aqui." />
      ) : (
        (invites.data ?? []).map((invite) => (
          <View
            key={invite.championshipId}
            style={{ backgroundColor: theme.colors.surface, borderRadius: theme.radii.md, padding: 12, marginBottom: 10, gap: 8 }}
          >
            <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{invite.championshipName}</Text>
            {rowError?.championshipId === invite.championshipId ? (
              <Text style={{ color: theme.colors.danger, fontSize: 12 }}>{rowError.message}</Text>
            ) : null}
            <View style={{ flexDirection: "row", gap: 8 }}>
              <View style={{ flex: 1 }}>
                <Button label="Aceitar" onPress={() => onRespond(invite.championshipId, true)} loading={respond.isPending} />
              </View>
              <View style={{ flex: 1 }}>
                <Button
                  label="Recusar"
                  variant="danger"
                  onPress={() => onRespond(invite.championshipId, false)}
                  loading={respond.isPending}
                />
              </View>
            </View>
          </View>
        ))
      )}
    </Screen>
  );
}
