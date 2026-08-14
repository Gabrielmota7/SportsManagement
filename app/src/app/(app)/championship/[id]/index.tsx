import { useMemo, useState } from "react";
import { ActivityIndicator, Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { Avatar } from "@/components/ui/Avatar";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useSessionStore } from "@/lib/session/store";
import {
  useChampionshipDetailQuery,
  useFinishChampionshipMutation,
  useStartChampionshipMutation,
} from "@/features/championship/queries";
import { useMyTeamsQuery } from "@/features/team/queries";

const STATUS_LABEL: Record<string, string> = {
  REGISTRATION: "Inscrições abertas",
  IN_PROGRESS: "Em andamento",
  FINISHED: "Encerrado",
};

const FORMAT_LABEL: Record<string, string> = {
  LEAGUE: "Liga",
  KNOCKOUT: "Mata-mata",
  GROUP_KNOCKOUT: "Grupos + mata-mata",
};

const TEAM_STATUS_LABEL: Record<string, string> = {
  PENDING: "Convite pendente",
  ACCEPTED: "Confirmado",
  DECLINED: "Recusou",
  REVOKED: "Revogado",
};

export default function ChampionshipOverviewScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const detail = useChampionshipDetailQuery(id);
  const myTeams = useMyTeamsQuery();
  const viewerId = useSessionStore((s) => s.user?.id);
  const start = useStartChampionshipMutation(id);
  const finish = useFinishChampionshipMutation(id);
  const [actionError, setActionError] = useState<string | null>(null);

  const myTeamEntry = useMemo(() => {
    if (!detail.data || !myTeams.data) return null;
    const myStaffTeamIds = new Set(
      myTeams.data.filter((t) => t.role === "HEAD_COACH" || t.role === "ASSISTANT_COACH").map((t) => t.team.id)
    );
    return detail.data.teams.find((t) => myStaffTeamIds.has(t.teamId)) ?? null;
  }, [detail.data, myTeams.data]);

  if (detail.isLoading || !detail.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Campeonato" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  const { championship, teams, staff } = detail.data;
  const myStaffRole = staff.find((s) => s.userId === viewerId)?.role ?? null;
  const isAdmin = myStaffRole === "ADMIN";
  const canManage = myStaffRole === "ADMIN" || myStaffRole === "MODERATOR";
  const isRegistration = championship.status === "REGISTRATION";
  const isInProgress = championship.status === "IN_PROGRESS";
  const isFinished = championship.status === "FINISHED";

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: championship.name }} />

      <View style={{ alignItems: "center", marginTop: 16, marginBottom: 24, gap: 10 }}>
        <Avatar id={championship.id} name={championship.name} size={72} />
        <Text style={[theme.typography.heading, { color: theme.colors.text, textAlign: "center" }]}>{championship.name}</Text>
        <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
          {FORMAT_LABEL[championship.format] ?? championship.format} · {STATUS_LABEL[championship.status] ?? championship.status}
        </Text>
      </View>

      {actionError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{actionError}</Text>
      ) : null}

      <View style={{ gap: 10, marginBottom: 24 }}>
        {canManage && isRegistration ? (
          <>
            <Button label="Convidar time" onPress={() => router.push(`/championship/${id}/invite-team`)} />
            <Button
              label="Criar time avulso"
              variant="secondary"
              onPress={() => router.push(`/championship/${id}/create-temp-team`)}
            />
          </>
        ) : null}

        {isAdmin && isRegistration ? (
          <Button
            label="Iniciar campeonato"
            variant="secondary"
            loading={start.isPending}
            onPress={() => {
              setActionError(null);
              start.mutate(undefined, { onError: (e) => setActionError(messageForError(e)) });
            }}
          />
        ) : null}

        {myTeamEntry ? (
          <Button
            label={`Meu elenco (${myTeamEntry.rosterCount})`}
            variant="secondary"
            onPress={() => router.push(`/championship/${id}/roster?teamId=${myTeamEntry.teamId}`)}
          />
        ) : null}

        {canManage && isInProgress ? (
          <>
            <Button label="Sortear" onPress={() => router.push(`/championship/${id}/draw`)} />
            <Button
              label="Criar partida manual"
              variant="secondary"
              onPress={() => router.push(`/championship/${id}/create-match`)}
            />
          </>
        ) : null}

        {isAdmin && isInProgress ? (
          <Button
            label="Finalizar campeonato"
            variant="danger"
            loading={finish.isPending}
            onPress={() => {
              setActionError(null);
              finish.mutate(undefined, { onError: (e) => setActionError(messageForError(e)) });
            }}
          />
        ) : null}

        {championship.format !== "KNOCKOUT" ? (
          <Button label="Classificação" variant="secondary" onPress={() => router.push(`/championship/${id}/standings`)} />
        ) : null}
        {championship.format !== "LEAGUE" ? (
          <Button label="Chaveamento" variant="secondary" onPress={() => router.push(`/championship/${id}/bracket`)} />
        ) : null}
        <Button label="Leaderboards" variant="secondary" onPress={() => router.push(`/championship/${id}/leaderboards`)} />

        {isFinished ? (
          <Button label="Prêmios" onPress={() => router.push(`/championship/${id}/awards`)} />
        ) : null}
      </View>

      <Text style={[theme.typography.label, { color: theme.colors.textMuted, marginBottom: 10, textTransform: "uppercase" }]}>
        Times
      </Text>
      {teams.length === 0 ? (
        <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>Nenhum time inscrito ainda.</Text>
      ) : (
        teams.map((t) => (
          <View
            key={t.teamId}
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
            <Avatar id={t.teamId} name={t.teamName} size={32} />
            <View style={{ flex: 1 }}>
              <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{t.teamName}</Text>
              <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
                {TEAM_STATUS_LABEL[t.status] ?? t.status} · {t.rosterCount} no elenco
              </Text>
            </View>
          </View>
        ))
      )}
    </Screen>
  );
}
