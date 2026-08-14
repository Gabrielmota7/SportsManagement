import { useEffect, useState } from "react";
import { ActivityIndicator, ScrollView, Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { Avatar } from "@/components/ui/Avatar";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useMatchDetailQuery } from "@/features/match/queries";
import { useMatchStatsQuery, useSetMatchStatsMutation } from "@/features/stats/queries";
import { useStatDefinitionsQuery } from "@/features/catalog/queries";

export default function MatchStatsScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const matchDetail = useMatchDetailQuery(id);
  const sportCode = matchDetail.data?.match.sportCode ?? "";
  const statDefs = useStatDefinitionsQuery(sportCode);
  const existingStats = useMatchStatsQuery(id);
  const setStats = useSetMatchStatsMutation(id);

  // chave "userId:statCode" -> texto digitado
  const [values, setValues] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    if (!existingStats.data || existingStats.data.length === 0) return;
    setValues((prev) => {
      if (Object.keys(prev).length > 0) return prev;
      const initial: Record<string, string> = {};
      for (const stat of existingStats.data!) initial[`${stat.userId}:${stat.statCode}`] = String(stat.value);
      return initial;
    });
  }, [existingStats.data]);

  if (matchDetail.isLoading || statDefs.isLoading || !matchDetail.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Registrar estatística" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  const participants = (matchDetail.data.participants ?? []).filter((p) => p.lineupRole !== "ABSENT");
  const defs = statDefs.data ?? [];

  const onSubmit = () => {
    setFormError(null);
    const entries = Object.entries(values)
      .filter(([, raw]) => raw.trim().length > 0)
      .map(([key, raw]) => {
        const [userId, statCode] = key.split(":");
        return { userId, statCode, value: Number(raw) };
      })
      .filter((e) => !Number.isNaN(e.value));

    if (entries.length === 0) {
      setFormError("Informe pelo menos uma estatística.");
      return;
    }

    setStats.mutate(
      { entries },
      {
        onSuccess: () => router.back(),
        onError: (error) => setFormError(messageForError(error)),
      }
    );
  };

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Registrar estatística" }} />
      <ScrollView showsVerticalScrollIndicator={false}>
        {defs.length === 0 ? (
          <Text style={[theme.typography.body, { color: theme.colors.textMuted }]}>
            Nenhuma estatística configurada para este esporte ainda.
          </Text>
        ) : (
          participants.map((p) => (
            <View
              key={p.userId}
              style={{ backgroundColor: theme.colors.surface, borderRadius: theme.radii.md, padding: 12, marginBottom: 10, gap: 8 }}
            >
              <View style={{ flexDirection: "row", alignItems: "center", gap: 10 }}>
                <Avatar id={p.userId} name={p.displayName} size={32} />
                <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{p.displayName}</Text>
              </View>
              <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 12 }}>
                {defs.map((def) => (
                  <View key={def.code} style={{ width: 100 }}>
                    <TextField
                      label={def.label}
                      keyboardType="decimal-pad"
                      value={values[`${p.userId}:${def.code}`] ?? ""}
                      onChangeText={(v) => setValues((prev) => ({ ...prev, [`${p.userId}:${def.code}`]: v }))}
                    />
                  </View>
                ))}
              </View>
            </View>
          ))
        )}

        {formError ? (
          <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
        ) : null}

        {defs.length > 0 ? <Button label="Salvar estatística" onPress={onSubmit} loading={setStats.isPending} /> : null}
      </ScrollView>
    </Screen>
  );
}
