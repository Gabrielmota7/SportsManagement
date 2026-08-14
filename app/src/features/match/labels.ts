/** Termo do placar por esporte — times de vôlei jogam sets, não gols. */
export function scoreUnitLabel(sportCode: string): string {
  switch (sportCode) {
    case "VOLLEYBALL":
    case "BEACH_VOLLEYBALL":
      return "Sets";
    default:
      return "Gols";
  }
}
