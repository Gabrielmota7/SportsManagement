import { StyleSheet, Text, View } from "react-native";

/**
 * Sem upload de imagem no protótipo (logoUrl/photoUrl existem mas não têm
 * endpoint de upload — decisão registrada em docs/FRONTEND_PLAN.md). Avatar
 * é gerado por iniciais + cor derivada do id, determinística por usuário/time.
 */
const PALETTE = ["#1D4ED8", "#0F766E", "#B91C1C", "#7C3AED", "#C2410C", "#0369A1", "#4D7C0F", "#BE185D"];

function colorForId(id: string): string {
  let hash = 0;
  for (let i = 0; i < id.length; i++) hash = (hash * 31 + id.charCodeAt(i)) >>> 0;
  return PALETTE[hash % PALETTE.length];
}

function initialsOf(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "?";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

interface AvatarProps {
  id: string;
  name: string;
  size?: number;
}

export function Avatar({ id, name, size = 40 }: AvatarProps) {
  const backgroundColor = colorForId(id);
  return (
    <View style={[styles.circle, { width: size, height: size, borderRadius: size / 2, backgroundColor }]}>
      <Text style={[styles.label, { fontSize: size * 0.4 }]}>{initialsOf(name)}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  circle: { alignItems: "center", justifyContent: "center" },
  label: { color: "#FFFFFF", fontWeight: "700" },
});
