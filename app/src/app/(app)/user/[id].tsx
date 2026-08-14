import { ActivityIndicator, ScrollView, Text, View } from "react-native";
import { Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Avatar } from "@/components/ui/Avatar";
import { EmptyState } from "@/components/ui/EmptyState";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useProfileQuery } from "@/features/profile/queries";

function placementLabel(placement: number): string {
  if (placement === 1) return "🥇";
  if (placement === 2) return "🥈";
  if (placement === 3) return "🥉";
  return `${placement}º`;
}

export default function AthleteProfileScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const profile = useProfileQuery(id);

  if (profile.isLoading) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Perfil" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  if (profile.isError || !profile.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Perfil" }} />
        <Text style={[theme.typography.body, { color: theme.colors.danger }]}>{messageForError(profile.error)}</Text>
      </Screen>
    );
  }

  const p = profile.data;
  const statsBySport = new Map<string, typeof p.careerStats>();
  for (const stat of p.careerStats) {
    const list = statsBySport.get(stat.sportCode) ?? [];
    list.push(stat);
    statsBySport.set(stat.sportCode, list);
  }

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: p.displayName }} />
      <ScrollView showsVerticalScrollIndicator={false}>
        <View style={{ alignItems: "center", marginTop: 8, marginBottom: 24, gap: 10 }}>
          <Avatar id={p.userId} name={p.displayName} size={80} />
          <Text style={[theme.typography.heading, { color: theme.colors.text }]}>{p.displayName}</Text>
          <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
            {p.careerAverageRating != null
              ? `Nota média de carreira: ${p.careerAverageRating.toFixed(1)}`
              : "Ainda sem nota de carreira (aguardando quórum)"}
          </Text>
        </View>

        <Section title="Estatísticas por esporte">
          {statsBySport.size === 0 ? (
            <EmptyState title="Nenhuma estatística registrada ainda" />
          ) : (
            Array.from(statsBySport.entries()).map(([sportCode, stats]) => (
              <View key={sportCode} style={{ marginBottom: 12 }}>
                <Text style={[theme.typography.bodyStrong, { color: theme.colors.text, marginBottom: 6 }]}>{sportCode}</Text>
                {stats.map((stat) => (
                  <View
                    key={stat.statCode}
                    style={{ flexDirection: "row", justifyContent: "space-between", paddingVertical: 6 }}
                  >
                    <Text style={[theme.typography.body, { color: theme.colors.textMuted }]}>{stat.statLabel}</Text>
                    <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{stat.aggregatedValue}</Text>
                  </View>
                ))}
              </View>
            ))
          )}
        </Section>

        <Section title="Prêmios">
          {p.awards.length === 0 ? (
            <EmptyState title="Nenhum prêmio ainda" />
          ) : (
            p.awards.map((award) => (
              <View key={award.id} style={{ backgroundColor: theme.colors.surface, borderRadius: theme.radii.md, padding: 12, marginBottom: 8 }}>
                <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{award.title}</Text>
                <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginTop: 2 }]}>
                  {award.winnerTeamName}
                </Text>
              </View>
            ))
          )}
        </Section>

        <Section title="Conquistas de equipe">
          {p.achievements.length === 0 ? (
            <EmptyState title="Nenhuma conquista ainda" />
          ) : (
            p.achievements.map((a, index) => (
              <View
                key={`${a.championshipId}-${index}`}
                style={{ flexDirection: "row", alignItems: "center", gap: 10, marginBottom: 8 }}
              >
                <Text style={{ fontSize: 20 }}>{placementLabel(a.placement)}</Text>
                <Text style={[theme.typography.body, { color: theme.colors.text }]}>{a.championshipName}</Text>
              </View>
            ))
          )}
        </Section>
      </ScrollView>
    </Screen>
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
