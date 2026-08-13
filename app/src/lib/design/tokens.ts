/**
 * Tokens de design. Uma fonte só pra cor/espaçamento/tipografia — telas nunca
 * usam valor literal (hex, px) direto, sempre um token daqui.
 */

export const colors = {
  light: {
    background: "#FFFFFF",
    surface: "#F5F7FA",
    surfaceAlt: "#E6F4FE",
    border: "#DDE3EA",
    text: "#0F172A",
    textMuted: "#5B6472",
    primary: "#1D4ED8",
    primaryText: "#FFFFFF",
    success: "#16A34A",
    warning: "#D97706",
    danger: "#DC2626",
    overlay: "rgba(15, 23, 42, 0.5)",
  },
  dark: {
    background: "#0B1220",
    surface: "#111827",
    surfaceAlt: "#1E293B",
    border: "#293548",
    text: "#F1F5F9",
    textMuted: "#94A3B8",
    primary: "#3B82F6",
    primaryText: "#0B1220",
    success: "#22C55E",
    warning: "#F59E0B",
    danger: "#EF4444",
    overlay: "rgba(0, 0, 0, 0.6)",
  },
} as const;

export const spacing = {
  xs: 4,
  sm: 8,
  md: 12,
  lg: 16,
  xl: 24,
  xxl: 32,
} as const;

export const radii = {
  sm: 6,
  md: 10,
  lg: 16,
  pill: 999,
} as const;

export const typography = {
  title: { fontSize: 28, fontWeight: "700" as const, lineHeight: 34 },
  heading: { fontSize: 20, fontWeight: "700" as const, lineHeight: 26 },
  subheading: { fontSize: 16, fontWeight: "600" as const, lineHeight: 22 },
  body: { fontSize: 15, fontWeight: "400" as const, lineHeight: 21 },
  bodyStrong: { fontSize: 15, fontWeight: "600" as const, lineHeight: 21 },
  caption: { fontSize: 13, fontWeight: "400" as const, lineHeight: 18 },
  label: { fontSize: 12, fontWeight: "600" as const, lineHeight: 16 },
} as const;

export type ColorScheme = keyof typeof colors;
export type ThemeColors = { [K in keyof (typeof colors)["light"]]: string };
