import { z } from "zod";

// Espelha championship/dto/ChampionshipDtos.kt CreateChampionshipRequest.
export const createChampionshipSchema = z
  .object({
    name: z.string().min(2, "Mínimo de 2 caracteres.").max(80, "Máximo de 80 caracteres."),
    sportCode: z.string().min(1, "Escolha um esporte."),
    format: z.enum(["LEAGUE", "KNOCKOUT", "GROUP_KNOCKOUT"], { message: "Escolha um formato." }),
    minRosterSize: z.string().regex(/^\d+$/, "Informe um número."),
    maxRosterSize: z.string().regex(/^\d+$/, "Informe um número."),
    doubleRoundRobin: z.boolean(),
    autoStartKnockoutPhase: z.boolean(),
    thirdPlaceMatch: z.boolean(),
  })
  .refine((v) => Number(v.maxRosterSize) >= Number(v.minRosterSize), {
    message: "O máximo do elenco não pode ser menor que o mínimo.",
    path: ["maxRosterSize"],
  });
export type CreateChampionshipFormValues = z.infer<typeof createChampionshipSchema>;

// Espelha championship/dto/ChampionshipDtos.kt TriggerDrawRequest. groupCount/
// qualifiersPerGroup só são exigidos pelo backend quando format = GROUP_KNOCKOUT —
// a tela decide se manda esse par com base no formato do campeonato, não este schema.
export const triggerDrawSchema = z
  .object({
    date: z.string().regex(/^\d{4}-\d{2}-\d{2}$/, "Data inválida (AAAA-MM-DD)."),
    time: z.string().regex(/^\d{2}:\d{2}$/, "Hora inválida (HH:MM)."),
    roundIntervalDays: z.string().regex(/^\d+$/, "Informe um número."),
    groupCount: z.string().regex(/^\d+$/, "Informe um número.").optional(),
    qualifiersPerGroup: z.string().regex(/^\d+$/, "Informe um número.").optional(),
  })
  .refine((v) => new Date(`${v.date}T${v.time}:00`).getTime() > Date.now(), {
    message: "O sorteio precisa começar numa data futura.",
    path: ["time"],
  });
export type TriggerDrawFormValues = z.infer<typeof triggerDrawSchema>;

// Espelha championship/dto/ChampionshipDtos.kt CreateAwardRequest.
export const createAwardSchema = z.object({
  title: z.string().min(2, "Mínimo de 2 caracteres.").max(80, "Máximo de 80 caracteres."),
  statCode: z.string().optional(),
  winnerUserId: z.string().min(1, "Escolha o atleta premiado."),
  winnerTeamId: z.string().min(1, "Escolha o time do atleta."),
});
export type CreateAwardFormValues = z.infer<typeof createAwardSchema>;
