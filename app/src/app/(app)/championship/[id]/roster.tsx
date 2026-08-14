import { useState } from "react";
import { ActivityIndicator, Pressable, Text, View } from "react-native";
import { Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { Avatar } from "@/components/ui/Avatar";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useChampionshipDetailQuery, useSetChampionshipRosterMutation } from "@/features/championship/queries";
import { useTeamDetailQuery } from "@/features/team/queries";

export default function ChampionshipRosterScreen() {
  const theme = useTheme();
  const { id, teamId } = useLocalSearchParams<{ id: string; teamId: string }>();
  const championship = useChampionshipDetailQuery(id);
  const team = useTeamDetailQuery(teamId);
  const setRoster = useSetChampionshipRosterMutation(id, teamId);

  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [formError, setFormError] = useState<string | null>(null);

  const toggle = (userId: string) =>
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(userId)) next.delete(userId);
      else next.add(userId);
      return next;
    });

  const onSubmit = () => {
    setFormError(null);
    const min = championship.data?.championship.minRosterSize ?? 1;
    const max = championship.data?.championship.maxRosterSize ?? Infinity;
    if (selected.size < min || selected.size > max) {
      setFormError(`Escolha entre ${min} e ${max} atletas.`);
      return;
    }
    setRoster.mutate(
      { userIds: Array.from(selected) },
      { onError: (error) => setFormError(messageForError(error)) }
    );
  };

  if (championship.isLoading || team.isLoading || !championship.data || !team.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Elenco do campeonato" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  const { minRosterSize, maxRosterSize } = championship.data.championship;

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Elenco do campeonato" }} />
      <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginBottom: 16 }]}>
        Escolha entre {minRosterSize} e {maxRosterSize} atletas do elenco de {team.data.team.name}.
        Selecionados: {selected.size}
      </Text>

      {team.data.members.map((member) => {
        const isSelected = selected.has(member.userId);
        return (
          <Pressable
            key={member.userId}
            onPress={() => toggle(member.userId)}
            style={{
              flexDirection: "row",
              alignItems: "center",
              gap: 12,
              backgroundColor: isSelected ? theme.colors.surfaceAlt : theme.colors.surface,
              borderRadius: theme.radii.md,
              borderWidth: isSelected ? 1.5 : 0,
              borderColor: theme.colors.primary,
              padding: 12,
              marginBottom: 8,
            }}
          >
            <Avatar id={member.userId} name={member.displayName} size={32} />
            <View style={{ flex: 1 }}>
              <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{member.displayName}</Text>
            </View>
            {isSelected ? <Text style={{ color: theme.colors.primary, fontWeight: "700" }}>✓</Text> : null}
          </Pressable>
        );
      })}

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12, marginTop: 8 }]}>
          {formError}
        </Text>
      ) : null}

      <View style={{ marginTop: 8 }}>
        <Button label="Salvar elenco" onPress={onSubmit} loading={setRoster.isPending} />
      </View>
    </Screen>
  );
}
