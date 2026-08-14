import { useMemo } from "react";
import { useQueries } from "@tanstack/react-query";
import { Pressable, RefreshControl, ScrollView, Text, View } from "react-native";
import { router } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { EmptyState } from "@/components/ui/EmptyState";
import { Avatar } from "@/components/ui/Avatar";
import { useTheme } from "@/lib/design/theme";
import { useSessionStore } from "@/lib/session/store";
import { useAgendaQuery } from "@/features/match/queries";
import { useMyTeamsQuery } from "@/features/team/queries";
import { teamApi } from "@/features/team/api";
import { teamKeys } from "@/features/team/queries";
import { useMyChampionshipsQuery } from "@/features/championship/queries";
import type { MyTeamDto } from "@/features/team/types";

/**
 * Home é "o que preciso fazer agora", não uma lista de tudo (ver FRONTEND_PLAN.md,
 * item 1). Também é a tela que dispara várias queries autenticadas de uma vez ao
 * abrir — o cenário exato que exercita o refresh single-flight (lib/http/refresh.ts).
 */
export default function HomeScreen() {
  const theme = useTheme();
  const user = useSessionStore((s) => s.user);
  const agenda = useAgendaQuery();
  const teams = useMyTeamsQuery();
  const championships = useMyChampionshipsQuery();

  const refreshing = agenda.isFetching || teams.isFetching || championships.isFetching;
  const onRefresh = () => {
    void agenda.refetch();
    void teams.refetch();
    void championships.refetch();
  };

  const nextMatch = useMemo(() => agenda.data?.[0], [agenda.data]);
  const openForVoting = useMemo(
    () => (agenda.data ?? []).filter((m) => m.status === "FINISHED" && m.votingStatus === "OPEN"),
    [agenda.data]
  );

  return (
    <Screen>
      <ScrollView
        showsVerticalScrollIndicator={false}
        refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} tintColor={theme.colors.primary} />}
      >
        <View style={{ paddingTop: 8, paddingBottom: 24 }}>
          <Text style={[theme.typography.title, { color: theme.colors.text }]}>Olá, {user?.displayName ?? ""}</Text>
        </View>

        {user && !user.nickname ? (
          <Pressable
            onPress={() => router.push("/nickname")}
            style={{
              backgroundColor: theme.colors.surfaceAlt,
              borderRadius: theme.radii.md,
              padding: 14,
              marginBottom: 20,
            }}
          >
            <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>Escolha seu apelido</Text>
            <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginTop: 2 }]}>
              Identifica você em times e campeonatos. Só pode ser definido uma vez.
            </Text>
          </Pressable>
        ) : null}

        {openForVoting.length > 0 ? (
          <Section title="Avalie a partida">
            {openForVoting.map((m) => (
              <Pressable key={m.id} onPress={() => router.push(`/match/${m.id}/votes`)}>
                <View style={{ backgroundColor: theme.colors.surfaceAlt, borderRadius: theme.radii.md, padding: 14, marginBottom: 8 }}>
                  <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>
                    {m.homeTeamName} x {m.awayTeamName ?? "A definir"}
                  </Text>
                  <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginTop: 2 }]}>
                    Toque para avaliar
                  </Text>
                </View>
              </Pressable>
            ))}
          </Section>
        ) : null}

        <CommissionSection teams={teams.data ?? []} />

        <Section title="Próxima partida">
          {nextMatch ? (
            <Pressable onPress={() => router.push(`/match/${nextMatch.id}`)}>
              <MatchRow
                home={nextMatch.homeTeamName}
                away={nextMatch.awayTeamName}
                scheduledAt={nextMatch.scheduledAt}
                location={nextMatch.location}
              />
            </Pressable>
          ) : (
            <EmptyState title="Nenhuma partida agendada" description="Partidas dos seus times aparecem aqui." />
          )}
        </Section>

        <Section title="Meus times">
          {teams.data && teams.data.length > 0 ? (
            teams.data.map((item) => (
              <Pressable key={item.team.id} onPress={() => router.push(`/team/${item.team.id}`)}>
                <Row id={item.team.id} name={item.team.name} subtitle={roleLabel(item.role)} />
              </Pressable>
            ))
          ) : (
            <EmptyState title="Você ainda não tem um time" description="Crie um time ou entre por convite." />
          )}
          <Pressable onPress={() => router.push("/team/create")} style={{ marginTop: 4 }}>
            <Text style={[theme.typography.caption, { color: theme.colors.primary }]}>+ Criar time</Text>
          </Pressable>
        </Section>

        <Section title="Meus campeonatos">
          {championships.data && championships.data.length > 0 ? (
            championships.data.map((item) => (
              <Pressable key={item.championship.id} onPress={() => router.push(`/championship/${item.championship.id}`)}>
                <Row id={item.championship.id} name={item.championship.name} subtitle={relationLabel(item.relation)} />
              </Pressable>
            ))
          ) : (
            <EmptyState title="Nenhum campeonato ainda" description="Campeonatos que você participa ou administra aparecem aqui." />
          )}
        </Section>
      </ScrollView>
    </Screen>
  );
}

/** Só aparece se o usuário for comissão de algum time — pendências agregadas por time. */
function CommissionSection({ teams }: { teams: MyTeamDto[] }) {
  const theme = useTheme();
  const staffTeams = useMemo(() => teams.filter((t) => t.role === "HEAD_COACH" || t.role === "ASSISTANT_COACH"), [teams]);

  const pendingQueries = useQueries({
    queries: staffTeams.map((t) => ({
      queryKey: teamKeys.pendingMembers(t.team.id),
      queryFn: () => teamApi.pendingMembers(t.team.id),
      enabled: staffTeams.length > 0,
    })),
  });
  const inviteQueries = useQueries({
    queries: staffTeams.map((t) => ({
      queryKey: teamKeys.championshipInvites(t.team.id),
      queryFn: () => teamApi.championshipInvites(t.team.id),
      enabled: staffTeams.length > 0,
    })),
  });

  const rows = staffTeams
    .map((t, index) => {
      const pendingCount = pendingQueries[index]?.data?.length ?? 0;
      const inviteCount = inviteQueries[index]?.data?.length ?? 0;
      return { team: t.team, total: pendingCount + inviteCount };
    })
    .filter((r) => r.total > 0);

  if (staffTeams.length === 0 || rows.length === 0) return null;

  return (
    <Section title="Comissão">
      {rows.map((r) => (
        <Pressable key={r.team.id} onPress={() => router.push(`/team/${r.team.id}`)}>
          <View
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
            <Avatar id={r.team.id} name={r.team.name} size={36} />
            <View style={{ flex: 1 }}>
              <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{r.team.name}</Text>
              <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
                {r.total} pendência{r.total === 1 ? "" : "s"}
              </Text>
            </View>
          </View>
        </Pressable>
      ))}
    </Section>
  );
}

function Section({ title, children }: { title: string; children: React.ReactNode }) {
  const theme = useTheme();
  return (
    <View style={{ marginBottom: 24 }}>
      <Text style={[theme.typography.label, { color: theme.colors.textMuted, marginBottom: 10, textTransform: "uppercase" }]}>
        {title}
      </Text>
      {children}
    </View>
  );
}

function Row({ id, name, subtitle }: { id: string; name: string; subtitle: string }) {
  const theme = useTheme();
  return (
    <View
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
      <Avatar id={id} name={name} size={36} />
      <View style={{ flex: 1 }}>
        <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{name}</Text>
        <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>{subtitle}</Text>
      </View>
    </View>
  );
}

function MatchRow({
  home,
  away,
  scheduledAt,
  location,
}: {
  home: string;
  away: string | null;
  scheduledAt: string;
  location: string | null;
}) {
  const theme = useTheme();
  const date = new Date(scheduledAt);
  const formatted = date.toLocaleString("pt-BR", { day: "2-digit", month: "2-digit", hour: "2-digit", minute: "2-digit" });
  return (
    <View style={{ backgroundColor: theme.colors.surface, borderRadius: theme.radii.md, padding: 14 }}>
      <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>
        {home} x {away ?? "A definir"}
      </Text>
      <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginTop: 4 }]}>
        {formatted}
        {location ? ` · ${location}` : ""}
      </Text>
    </View>
  );
}

function roleLabel(role: string): string {
  switch (role) {
    case "HEAD_COACH":
      return "Técnico responsável";
    case "ASSISTANT_COACH":
      return "Comissão técnica";
    default:
      return "Atleta";
  }
}

function relationLabel(relation: string): string {
  switch (relation) {
    case "ADMIN":
      return "Você administra";
    case "MODERATOR":
      return "Você modera";
    case "TEAM_STAFF":
      return "Sua equipe participa";
    default:
      return "Você participa";
  }
}
