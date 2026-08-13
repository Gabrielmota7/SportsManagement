import { StyleSheet, Text, View } from "react-native";
import { useTheme } from "../../lib/design/theme";

interface EmptyStateProps {
  title: string;
  description?: string;
}

/** Estado vazio ensina o próximo passo em vez de só dizer "nada aqui" (ver FRONTEND_PLAN.md, item 10). */
export function EmptyState({ title, description }: EmptyStateProps) {
  const theme = useTheme();
  return (
    <View style={styles.wrapper}>
      <Text style={[styles.title, { color: theme.colors.text }]}>{title}</Text>
      {description ? <Text style={[styles.description, { color: theme.colors.textMuted }]}>{description}</Text> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  wrapper: { paddingVertical: 32, alignItems: "center", gap: 6 },
  title: { fontSize: 15, fontWeight: "600", textAlign: "center" },
  description: { fontSize: 13, textAlign: "center", maxWidth: 280 },
});
