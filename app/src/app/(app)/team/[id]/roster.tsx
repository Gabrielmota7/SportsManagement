import { ActivityIndicator, ScrollView, Text, View } from "react-native";
import { Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Avatar } from "@/components/ui/Avatar";
import { Button } from "@/components/ui/Button";
import { EmptyState } from "@/components/ui/EmptyState";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import {
  useApproveMemberMutation,
  useRejectMemberMutation,
  usePendingMembersQuery,
  useTeamDetailQuery,
} from "@/features/team/queries";

const ROLE_LABEL: Record<string, string> = {
  HEAD_COACH: "Técnico responsável",
  ASSISTANT_COACH: "Comissão técnica",
  ATHLETE: "Atleta",
};

const GENDER_LABEL: Record<string, string> = {
  MALE: "Masculino",
  FEMALE: "Feminino",
  MIXED: "Misto",
};

export default function TeamRosterScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const detail = useTeamDetailQuery(id);
  const isStaff = detail.data?.viewerRole === "HEAD_COACH" || detail.data?.viewerRole === "ASSISTANT_COACH";
  const pending = usePendingMembersQuery(isStaff ? id : "");
  const approve = useApproveMemberMutation(id);
  const reject = useRejectMemberMutation(id);

  if (detail.isLoading || !detail.data) {
    return (
      <Screen>
        <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Elenco" }} />
        <ActivityIndicator color={theme.colors.primary} />
      </Screen>
    );
  }

  return (
    <Screen>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Elenco" }} />
      <ScrollView showsVerticalScrollIndicator={false}>
        {isStaff && pending.data && pending.data.length > 0 ? (
          <View style={{ marginBottom: 24 }}>
            <Text style={[theme.typography.label, { color: theme.colors.textMuted, marginBottom: 10, textTransform: "uppercase" }]}>
              Aguardando aprovação
            </Text>
            {pending.data.map((member) => (
              <View
                key={member.userId}
                style={{
                  backgroundColor: theme.colors.surfaceAlt,
                  borderRadius: theme.radii.md,
                  padding: 12,
                  marginBottom: 8,
                  gap: 10,
                }}
              >
                <View style={{ flexDirection: "row", alignItems: "center", gap: 10 }}>
                  <Avatar id={member.userId} name={member.displayName} size={36} />
                  <View style={{ flex: 1 }}>
                    <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{member.displayName}</Text>
                    <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
                      Entrando como {ROLE_LABEL[member.role] ?? member.role}
                      {member.gender ? ` · ${GENDER_LABEL[member.gender] ?? member.gender}` : ""}
                    </Text>
                  </View>
                </View>
                {approve.isError ? (
                  <Text style={{ color: theme.colors.danger, fontSize: 12 }}>{messageForError(approve.error)}</Text>
                ) : null}
                <View style={{ flexDirection: "row", gap: 8 }}>
                  <View style={{ flex: 1 }}>
                    <Button label="Aprovar" onPress={() => approve.mutate(member.userId)} loading={approve.isPending} />
                  </View>
                  <View style={{ flex: 1 }}>
                    <Button
                      label="Rejeitar"
                      variant="danger"
                      onPress={() => reject.mutate(member.userId)}
                      loading={reject.isPending}
                    />
                  </View>
                </View>
              </View>
            ))}
          </View>
        ) : null}

        <Text style={[theme.typography.label, { color: theme.colors.textMuted, marginBottom: 10, textTransform: "uppercase" }]}>
          Elenco ativo
        </Text>
        {detail.data.members.length === 0 ? (
          <EmptyState title="Nenhum membro visível" />
        ) : (
          detail.data.members.map((member) => (
            <View
              key={member.userId}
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
              <Avatar id={member.userId} name={member.displayName} size={36} />
              <View style={{ flex: 1 }}>
                <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{member.displayName}</Text>
                <Text style={[theme.typography.caption, { color: theme.colors.textMuted }]}>
                  {ROLE_LABEL[member.role] ?? member.role}
                  {member.gender ? ` · ${GENDER_LABEL[member.gender] ?? member.gender}` : ""}
                  {member.jerseyNumber != null ? ` · #${member.jerseyNumber}` : ""}
                </Text>
              </View>
            </View>
          ))
        )}
      </ScrollView>
    </Screen>
  );
}
