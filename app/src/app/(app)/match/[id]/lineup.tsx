import { useEffect, useMemo, useState } from "react";
import { ActivityIndicator, ScrollView, Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { Avatar } from "@/components/ui/Avatar";
import { SegmentedControl } from "@/components/ui/SegmentedControl";
import { ChipSelect } from "@/components/ui/ChipSelect";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useMatchDetailQuery, useSetLineupMutation } from "@/features/match/queries";
import { useTeamDetailQuery } from "@/features/team/queries";
import type { AbsenceReason, LineupRole } from "@/features/match/types";

const ROLE_OPTIONS = [
  { value: "STARTER", label: "Titular" },
  { value: "BENCH", label: "Banco" },
  { value: "ABSENT", label: "Ausente" },
];

const ABSENCE_OPTIONS = [
  { value: "NO_SHOW", label: "Não avisou" },
  { value: "INJURED", label: "Lesionado" },
  { value: "SUSPENDED", label: "Suspenso" },
  { value: "EXCUSED", label: "Justificado" },
];

const GENDER_LABEL: Record<string, string> = {
  MALE: "Masculino",
  FEMALE: "Feminino",
  MIXED: "Misto",
};

interface RowState {
  role: LineupRole;
  reason: AbsenceReason | null;
}

export default function LineupScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const matchDetail = useMatchDetailQuery(id);
  const match = matchDetail.data?.match;

  const homeTeam = useTeamDetailQuery(match?.homeTeamId ?? "");
  const awayTeam = useTeamDetailQuery(match?.awayTeamId ?? "");

  const actingTeamId = useMemo(() => {
    if (homeTeam.data?.viewerRole === "HEAD_COACH" || homeTeam.data?.viewerRole === "ASSISTANT_COACH") {
      return match?.homeTeamId ?? null;
    }
    if (awayTeam.data?.viewerRole === "HEAD_COACH" || awayTeam.data?.viewerRole === "ASSISTANT_COACH") {
      return match?.awayTeamId ?? null;
    }
    return null;
  }, [homeTeam.data, awayTeam.data, match]);

  const actingTeamDetail = actingTeamId === match?.homeTeamId ? homeTeam.data : actingTeamId === match?.awayTeamId ? awayTeam.data : null;

  const [rows, setRows] = useState<Record<string, RowState>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const setLineup = useSetLineupMutation(id);

  useEffect(() => {
    if (!actingTeamDetail) return;
    const existing = matchDetail.data?.participants ?? [];
    setRows((prev) => {
      if (Object.keys(prev).length > 0) return prev;
      const initial: Record<string, RowState> = {};
      for (const member of actingTeamDetail.members) {
        const p = existing.find((e) => e.userId === member.userId);
        initial[member.userId] = { role: p?.lineupRole ?? "BENCH", reason: p?.absenceReason ?? null };
      }
      return initial;
    });
  }, [actingTeamDetail, matchDetail.data]);

  const onSave = () => {
    setFormError(null);
    const entries = Object.entries(rows).map(([userId, state]) => ({
      userId,
      lineupRole: state.role,
      absenceReason: state.role === "ABSENT" ? (state.reason ?? undefined) : undefined,
    }));

    const missingReason = entries.some((e) => e.lineupRole === "ABSENT" && !e.absenceReason);
    if (missingReason) {
      setFormError("Informe o motivo de todos os ausentes antes de salvar.");
      return;
    }

    setLineup.mutate(
      { entries },
      {
        onSuccess: () => router.back(),
        onError: (error) => setFormError(messageForError(error)),
      }
    );
  };

  if (matchDetail.isLoading || homeTeam.isLoading || (match?.awayTeamId && awayTeam.isLoading)) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Escalação" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  if (!actingTeamDetail) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Escalação" }} />
        <Text style={[theme.typography.body, { color: theme.colors.textMuted }]}>
          Você precisa ser da comissão técnica de um dos dois times pra montar a escalação.
        </Text>
      </Screen>
    );
  }

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: `Escalação · ${actingTeamDetail.team.name}` }} />
      <ScrollView showsVerticalScrollIndicator={false}>
        {actingTeamDetail.members.map((member) => {
          const state = rows[member.userId] ?? { role: "BENCH" as LineupRole, reason: null };
          return (
            <View
              key={member.userId}
              style={{
                backgroundColor: theme.colors.surface,
                borderRadius: theme.radii.md,
                padding: 12,
                marginBottom: 10,
                gap: 10,
              }}
            >
              <View style={{ flexDirection: "row", alignItems: "center", gap: 10 }}>
                <Avatar id={member.userId} name={member.displayName} size={32} />
                <View style={{ flex: 1 }}>
                  <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{member.displayName}</Text>
                  {member.gender ? (
                    <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
                      {GENDER_LABEL[member.gender] ?? member.gender}
                    </Text>
                  ) : null}
                </View>
              </View>
              <SegmentedControl
                options={ROLE_OPTIONS}
                value={state.role}
                onChange={(v) =>
                  setRows((prev) => ({ ...prev, [member.userId]: { role: v as LineupRole, reason: prev[member.userId]?.reason ?? null } }))
                }
              />
              {state.role === "ABSENT" ? (
                <ChipSelect
                  label="Motivo"
                  options={ABSENCE_OPTIONS}
                  value={state.reason}
                  onChange={(v) => setRows((prev) => ({ ...prev, [member.userId]: { role: "ABSENT", reason: v as AbsenceReason } }))}
                />
              ) : null}
            </View>
          );
        })}

        {formError ? (
          <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
        ) : null}

        <Button label="Salvar escalação" onPress={onSave} loading={setLineup.isPending} />
      </ScrollView>
    </Screen>
  );
}
