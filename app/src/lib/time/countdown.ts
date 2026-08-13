/** "2 dias" / "5h 30min" / "12min" / "Encerrada" — usado no card da partida e na tela de votação. */
export function formatTimeRemaining(closesAt: string): string {
  const diffMs = new Date(closesAt).getTime() - Date.now();
  if (diffMs <= 0) return "Encerrada";

  const totalMinutes = Math.floor(diffMs / 60_000);
  const days = Math.floor(totalMinutes / (60 * 24));
  const hours = Math.floor((totalMinutes % (60 * 24)) / 60);
  const minutes = totalMinutes % 60;

  if (days > 0) return `${days} dia${days === 1 ? "" : "s"}`;
  if (hours > 0) return `${hours}h ${minutes}min`;
  return `${minutes}min`;
}
