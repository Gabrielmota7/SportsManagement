import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { useTheme } from "../../lib/design/theme";

export interface ChipOption {
  value: string;
  label: string;
}

interface ChipSelectProps {
  label: string;
  options: ChipOption[];
  value: string | null;
  onChange: (value: string) => void;
}

/** Seletor único horizontal — usado onde não há picker nativo (esporte, categoria, gênero). */
export function ChipSelect({ label, options, value, onChange }: ChipSelectProps) {
  const theme = useTheme();
  return (
    <View style={styles.wrapper}>
      <Text style={[styles.label, { color: theme.colors.textMuted }]}>{label}</Text>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.row}>
        {options.map((option) => {
          const selected = option.value === value;
          return (
            <Pressable
              key={option.value}
              onPress={() => onChange(option.value)}
              style={[
                styles.chip,
                {
                  borderRadius: theme.radii.pill,
                  borderColor: selected ? theme.colors.primary : theme.colors.border,
                  backgroundColor: selected ? theme.colors.primary : theme.colors.surface,
                },
              ]}
            >
              <Text style={[styles.chipLabel, { color: selected ? theme.colors.primaryText : theme.colors.text }]}>
                {option.label}
              </Text>
            </Pressable>
          );
        })}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  wrapper: { marginBottom: 14, gap: 6 },
  label: { fontSize: 12, fontWeight: "600" },
  row: { gap: 8, paddingVertical: 2 },
  chip: { borderWidth: 1.5, paddingVertical: 8, paddingHorizontal: 14 },
  chipLabel: { fontSize: 13, fontWeight: "600" },
});
