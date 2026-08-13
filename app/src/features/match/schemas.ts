import { z } from "zod";

// Espelha match/dto/MatchDtos.kt CreateMatchRequest. Sem busca de time cadastrado nesta
// fatia (ver docs/FRONTEND_PLAN.md) — só adversário avulso por nome.
export const createMatchSchema = z
  .object({
    awayTeamName: z.string().min(2, "Mínimo de 2 caracteres.").max(60, "Máximo de 60 caracteres."),
    date: z.string().regex(/^\d{4}-\d{2}-\d{2}$/, "Data inválida (AAAA-MM-DD)."),
    time: z.string().regex(/^\d{2}:\d{2}$/, "Hora inválida (HH:MM)."),
    location: z.string().max(120, "Máximo de 120 caracteres.").optional(),
  })
  .refine((v) => new Date(`${v.date}T${v.time}:00`).getTime() > Date.now(), {
    message: "A partida precisa ser marcada para uma data futura.",
    path: ["time"],
  });
export type CreateMatchFormValues = z.infer<typeof createMatchSchema>;

export const finishMatchSchema = z.object({
  homeScore: z.string().regex(/^\d+$/, "Informe um número."),
  awayScore: z.string().regex(/^\d+$/, "Informe um número."),
});
export type FinishMatchFormValues = z.infer<typeof finishMatchSchema>;
