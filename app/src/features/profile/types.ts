import type { ChampionshipAwardDto } from "../championship/types";
import type { TeamAchievementDto } from "../team/types";

/** Espelha com.sportsapp.profile.dto.CareerStatDto. */
export interface CareerStatDto {
  sportCode: string;
  statCode: string;
  statLabel: string;
  aggregatedValue: number;
}

/** Espelha com.sportsapp.profile.dto.AthleteProfileDto. */
export interface AthleteProfileDto {
  userId: string;
  displayName: string;
  photoUrl: string | null;
  /** null se nenhuma partida ainda atingiu quórum de avaliação. */
  careerAverageRating: number | null;
  careerStats: CareerStatDto[];
  awards: ChampionshipAwardDto[];
  achievements: TeamAchievementDto[];
}
