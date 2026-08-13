import { Text, View } from "react-native";
import { router } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { Avatar } from "@/components/ui/Avatar";
import { useTheme } from "@/lib/design/theme";
import { useSessionStore } from "@/lib/session/store";
import { useLogoutMutation } from "@/features/auth/queries";

export default function ProfileScreen() {
  const theme = useTheme();
  const user = useSessionStore((s) => s.user);
  const logout = useLogoutMutation();

  if (!user) return null;

  return (
    <Screen>
      <View style={{ alignItems: "center", marginTop: 24, marginBottom: 32, gap: 12 }}>
        <Avatar id={user.id} name={user.displayName} size={72} />
        <View style={{ alignItems: "center" }}>
          <Text style={[theme.typography.heading, { color: theme.colors.text }]}>{user.displayName}</Text>
          {user.nickname ? (
            <Text style={[theme.typography.body, { color: theme.colors.textMuted }]}>@{user.nickname}</Text>
          ) : (
            <Text
              style={[theme.typography.caption, { color: theme.colors.primary, marginTop: 4 }]}
              onPress={() => router.push("/nickname")}
            >
              Escolher apelido
            </Text>
          )}
        </View>
      </View>

      <InfoRow label="Email" value={user.email ?? "—"} />
      <InfoRow label="Papel" value={[user.isCoach && "Técnico", user.isAthlete && "Atleta"].filter(Boolean).join(" · ") || "—"} />
      <InfoRow label="Email verificado" value={user.emailVerified ? "Sim" : "Não"} />

      {user.isAthlete ? (
        <View style={{ marginTop: 20 }}>
          <Button label="Ver meu perfil de carreira" variant="secondary" onPress={() => router.push(`/user/${user.id}`)} />
        </View>
      ) : null}

      <View style={{ marginTop: 12 }}>
        <Button label="Sair" variant="danger" onPress={() => logout.mutate()} loading={logout.isPending} />
      </View>
    </Screen>
  );
}

function InfoRow({ label, value }: { label: string; value: string }) {
  const theme = useTheme();
  return (
    <View
      style={{
        flexDirection: "row",
        justifyContent: "space-between",
        paddingVertical: 12,
        borderBottomWidth: 1,
        borderBottomColor: theme.colors.border,
      }}
    >
      <Text style={[theme.typography.body, { color: theme.colors.textMuted }]}>{label}</Text>
      <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{value}</Text>
    </View>
  );
}
