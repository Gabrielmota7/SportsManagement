import { useColorScheme } from "react-native";
import { colors, radii, spacing, typography, type ThemeColors } from "./tokens";

export interface Theme {
  colors: ThemeColors;
  spacing: typeof spacing;
  radii: typeof radii;
  typography: typeof typography;
  scheme: "light" | "dark";
}

export function useTheme(): Theme {
  const scheme = useColorScheme() === "dark" ? "dark" : "light";
  return { colors: colors[scheme], spacing, radii, typography, scheme };
}
