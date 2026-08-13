import { useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { router } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { useOnboardingDraftStore } from "@/features/auth/onboardingDraft";

/** Primeira etapa do onboarding: papel. Pode ser os dois — não é exclusivo. */
export default function RoleScreen() {
  const theme = useTheme();
  const setRole = useOnboardingDraftStore((s) => s.setRole);
  const [isCoach, setIsCoach] = useState(false);
  const [isAthlete, setIsAthlete] = useState(false);

  const canContinue = isCoach || isAthlete;

  return (
    <Screen>
      <View style={{ marginTop: 48, marginBottom: 32 }}>
        <Text style={[theme.typography.title, { color: theme.colors.text }]}>Como você usa o SportsApp?</Text>
        <Text style={[theme.typography.body, { color: theme.colors.textMuted, marginTop: 4 }]}>
          Pode marcar as duas opções.
        </Text>
      </View>

      <RoleOption
        label="Sou técnico / comissão"
        description="Crio times, monto escalação e organizo campeonatos."
        selected={isCoach}
        onPress={() => setIsCoach((v) => !v)}
      />
      <RoleOption
        label="Sou atleta"
        description="Participo de partidas, sou avaliado e acompanho meu histórico."
        selected={isAthlete}
        onPress={() => setIsAthlete((v) => !v)}
      />

      <View style={{ marginTop: 24 }}>
        <Button
          label="Continuar"
          disabled={!canContinue}
          onPress={() => {
            setRole({ isCoach, isAthlete });
            router.push("/birthdate");
          }}
        />
      </View>
    </Screen>
  );
}

function RoleOption({
  label,
  description,
  selected,
  onPress,
}: {
  label: string;
  description: string;
  selected: boolean;
  onPress: () => void;
}) {
  const theme = useTheme();
  return (
    <Pressable
      onPress={onPress}
      style={[
        styles.option,
        {
          borderColor: selected ? theme.colors.primary : theme.colors.border,
          backgroundColor: selected ? theme.colors.surfaceAlt : theme.colors.surface,
          borderRadius: theme.radii.md,
        },
      ]}
    >
      <Text style={[theme.typography.bodyStrong, { color: theme.colors.text }]}>{label}</Text>
      <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginTop: 2 }]}>{description}</Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  option: { borderWidth: 1.5, padding: 16, marginBottom: 12 },
});
