import { z } from "zod";

// Espelha team/dto/TeamDtos.kt CreateTeamRequest.
export const createTeamSchema = z.object({
  name: z.string().min(2, "Mínimo de 2 caracteres.").max(60, "Máximo de 60 caracteres."),
  sportCode: z.string().min(1, "Escolha um esporte."),
  category: z.string().min(1, "Escolha uma categoria."),
  gender: z.enum(["MALE", "FEMALE", "MIXED"]),
  city: z.string().max(80, "Máximo de 80 caracteres.").optional(),
});
export type CreateTeamFormValues = z.infer<typeof createTeamSchema>;
