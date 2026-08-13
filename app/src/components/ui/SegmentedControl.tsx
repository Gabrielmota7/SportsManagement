import { Pressable, StyleSheet, Text, View } from "react-native";
import { useTheme } from "../../lib/design/theme";

export interface SegmentOption {
  value: string;
  label: string;
}

interface SegmentedControlProps {
  options: SegmentOption[];
  value: string;
  onChange: (value: string) => void;
}

export function SegmentedControl({ options, value, onChange }: SegmentedControlProps) {
  const theme = useTheme();
  return (
    <View style={[styles.wrapper, { backgroundColor: theme.colors.surface, borderRadius: theme.radii.sm }]}>
      {options.map((option) => {
        const selected = option.value === value;
        return (
          <Pressable
            key={option.value}
            onPress={() => onChange(option.value)}
            style={[
              styles.segment,
              { borderRadius: theme.radii.sm, backgroundColor: selected ? theme.colors.primary : "transparent" },
            ]}
          >
            <Text style={[styles.label, { color: selected ? theme.colors.primaryText : theme.colors.textMuted }]}>
              {option.label}
            </Text>
          </Pressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  wrapper: { flexDirection: "row", padding: 3, gap: 2 },
  segment: { flex: 1, paddingVertical: 8, alignItems: "center" },
  label: { fontSize: 12, fontWeight: "600" },
});
