import { useState } from "react";
import { ActivityIndicator, ScrollView, Text, View } from "react-native";
import { Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { ChipSelect } from "@/components/ui/ChipSelect";
import { Avatar } from "@/components/ui/Avatar";
import { EmptyState } from "@/components/ui/EmptyState";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useSessionStore } from "@/lib/session/store";
import { useSearchUsersQuery } from "@/features/auth/queries";
import {
  useAwardsQuery,
  useChampionshipDetailQuery,
  useCreateAwardMutation,
} from "@/features/championship/queries";

export default function AwardsScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const detail = useChampionshipDetailQuery(id);
  const awards = useAwardsQuery(id);
  const viewerId = useSessionStore((s) => s.user?.id);
  const createAward = useCreateAwardMutation(id);

  const [title, setTitle] = useState("");
  const [winnerTeamId, setWinnerTeamId] = useState<string | null>(null);
  const [userQuery, setUserQuery] = useState("");
  const [winnerUserId, setWinnerUserId] = useState<string | null>(null);
  const [winnerName, setWinnerName] = useState("");
  const [formError, setFormError] = useState<string | null>(null);

  const userResults = useSearchUsersQuery(userQuery);

  const myStaffRole = detail.data?.staff.find((s) => s.userId === viewerId)?.role ?? null;
  const canManage = myStaffRole === "ADMIN" || myStaffRole === "MODERATOR";
  const isFinished = detail.data?.championship.status === "FINISHED";
  const acceptedTeams = (detail.data?.teams ?? []).filter((t) => t.status === "ACCEPTED");

  const onSubmit = () => {
    setFormError(null);
    if (title.trim().length < 2) {
      setFormError("Informe o título do prêmio.");
      return;
    }
    if (!winnerTeamId || !winnerUserId) {
      setFormError("Escolha o time e o atleta premiado.");
      return;
    }
    createAward.mutate(
      { title: title.trim(), winnerTeamId, winnerUserId },
      {
        onSuccess: () => {
          setTitle("");
          setWinnerTeamId(null);
          setWinnerUserId(null);
          setWinnerName("");
          setUserQuery("");
        },
        onError: (error) => setFormError(messageForError(error)),
      }
    );
  };

  if (detail.isLoading || !detail.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Prêmios" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Prêmios" }} />
      <ScrollView showsVerticalScrollIndicator={false}>
        {(awards.data ?? []).length === 0 ? (
          <EmptyState title="Nenhum prêmio ainda" />
        ) : (
          (awards.data ?? []).map((award) => (
            <View
              key={award.id}
              style={{ flexDirection: "row", alignItems: "center", gap: 12, backgroundColor: theme.colors.surface, borderRadius: theme.radii.md, padding: 12, marginBottom: 8 }}
            >
              <Avatar id={award.winnerUserId} name={award.winnerDisplayName} size={36} />
              <View style={{ flex: 1 }}>
                <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{award.title}</Text>
                <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
                  {award.winnerDisplayName} · {award.winnerTeamName}
                </Text>
              </View>
            </View>
          ))
        )}

        {canManage && isFinished ? (
          <View style={{ marginTop: 24, gap: 4 }}>
            <Text style={[theme.typography.label, { color: theme.colors.textMuted, marginBottom: 10, textTransform: "uppercase" }]}>
              Criar prêmio
            </Text>

            <TextField label="Título" value={title} onChangeText={setTitle} />

            <ChipSelect
              label="Time do premiado"
              options={acceptedTeams.map((t) => ({ value: t.teamId, label: t.teamName }))}
              value={winnerTeamId}
              onChange={setWinnerTeamId}
            />

            <TextField
              label="Buscar atleta pelo nome"
              value={userQuery}
              onChangeText={(v) => {
                setUserQuery(v);
                setWinnerUserId(null);
                setWinnerName("");
              }}
            />
            {winnerUserId ? (
              <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginTop: -8, marginBottom: 12 }]}>
                Selecionado: {winnerName}
              </Text>
            ) : (
              (userResults.data ?? []).map((u) => (
                <Button
                  key={u.id}
                  label={u.displayName}
                  variant="secondary"
                  onPress={() => {
                    setWinnerUserId(u.id);
                    setWinnerName(u.displayName);
                  }}
                />
              ))
            )}

            {formError ? (
              <Text style={[theme.typography.caption, { color: theme.colors.danger, marginTop: 12, marginBottom: 4 }]}>
                {formError}
              </Text>
            ) : null}

            <View style={{ marginTop: 12 }}>
              <Button label="Premiar" onPress={onSubmit} loading={createAward.isPending} />
            </View>
          </View>
        ) : null}
      </ScrollView>
    </Screen>
  );
}
