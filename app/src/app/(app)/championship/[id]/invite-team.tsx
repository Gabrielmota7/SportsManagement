import { useState } from "react";
import { ActivityIndicator, Text, View } from "react-native";
import { Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { Avatar } from "@/components/ui/Avatar";
import { EmptyState } from "@/components/ui/EmptyState";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useChampionshipDetailQuery, useInviteTeamMutation } from "@/features/championship/queries";
import { useTeamSearchQuery } from "@/features/team/queries";

export default function InviteTeamScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const detail = useChampionshipDetailQuery(id);
  const [query, setQuery] = useState("");
  const [rowError, setRowError] = useState<{ teamId: string; message: string } | null>(null);
  const [invitedIds, setInvitedIds] = useState<Set<string>>(new Set());

  const results = useTeamSearchQuery(query, detail.data?.championship.sportCode);
  const inviteTeam = useInviteTeamMutation(id);

  const alreadyInvitedIds = new Set((detail.data?.teams ?? []).map((t) => t.teamId));

  const onInvite = (teamId: string) => {
    setRowError(null);
    inviteTeam.mutate(
      { teamId },
      {
        onSuccess: () => setInvitedIds((prev) => new Set(prev).add(teamId)),
        onError: (error) => setRowError({ teamId, message: messageForError(error) }),
      }
    );
  };

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Convidar time" }} />

      <TextField
        label="Buscar time pelo nome"
        placeholder="Mínimo de 2 caracteres"
        value={query}
        onChangeText={setQuery}
      />

      {results.isLoading && query.trim().length >= 2 ? <ActivityIndicator color={theme.colors.primary} /> : null}

      {query.trim().length >= 2 && !results.isLoading && (results.data ?? []).length === 0 ? (
        <EmptyState title="Nenhum time encontrado" description="Confira o nome ou tente outro esporte." />
      ) : null}

      {(results.data ?? []).map((team) => {
        const alreadyInvited = alreadyInvitedIds.has(team.id) || invitedIds.has(team.id);
        return (
          <View
            key={team.id}
            style={{
              flexDirection: "row",
              alignItems: "center",
              gap: 12,
              backgroundColor: theme.colors.surface,
              borderRadius: theme.radii.md,
              padding: 12,
              marginBottom: 8,
            }}
          >
            <Avatar id={team.id} name={team.name} size={36} />
            <View style={{ flex: 1 }}>
              <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{team.name}</Text>
              <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
                {team.sportCode}
                {team.city ? ` · ${team.city}` : ""}
              </Text>
              {rowError?.teamId === team.id ? (
                <Text style={{ color: theme.colors.danger, fontSize: 12, marginTop: 4 }}>{rowError.message}</Text>
              ) : null}
            </View>
            <Button
              label={alreadyInvited ? "Convidado" : "Convidar"}
              variant="secondary"
              disabled={alreadyInvited}
              loading={inviteTeam.isPending}
              onPress={() => onInvite(team.id)}
            />
          </View>
        );
      })}
    </Screen>
  );
}
