import { z } from "zod";

// Espelham as constraints de auth/dto/AuthDtos.kt — barram antes do round-trip.
export const loginSchema = z.object({
  email: z.string().email("Email inválido."),
  password: z.string().min(1, "Informe sua senha."),
});
export type LoginFormValues = z.infer<typeof loginSchema>;

export const registerSchema = z.object({
  displayName: z.string().min(2, "Mínimo de 2 caracteres.").max(80, "Máximo de 80 caracteres."),
  email: z.string().email("Email inválido.").max(254),
  password: z.string().min(8, "Mínimo de 8 caracteres.").max(72, "Máximo de 72 caracteres."),
});
export type RegisterFormValues = z.infer<typeof registerSchema>;

export const forgotPasswordSchema = z.object({
  email: z.string().email("Email inválido."),
});
export type ForgotPasswordFormValues = z.infer<typeof forgotPasswordSchema>;

const MIN_AGE_YEARS = 16;

export const birthDateSchema = z.object({
  birthDate: z
    .string()
    .regex(/^\d{4}-\d{2}-\d{2}$/, "Data inválida.")
    .refine((value) => {
      const date = new Date(value);
      if (Number.isNaN(date.getTime())) return false;
      const cutoff = new Date();
      cutoff.setFullYear(cutoff.getFullYear() - MIN_AGE_YEARS);
      return date <= cutoff;
    }, `É preciso ter ${MIN_AGE_YEARS} anos ou mais.`),
});
export type BirthDateFormValues = z.infer<typeof birthDateSchema>;

// Mesma regex do backend: SetNicknameRequest.
export const nicknameSchema = z.object({
  nickname: z
    .string()
    .min(3, "Mínimo de 3 caracteres.")
    .max(24, "Máximo de 24 caracteres.")
    .regex(/^[a-zA-Z0-9_.]+$/, "Só letras, números, ponto e underscore."),
});
export type NicknameFormValues = z.infer<typeof nicknameSchema>;
