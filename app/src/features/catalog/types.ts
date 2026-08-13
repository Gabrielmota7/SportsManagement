/** Espelha com.sportsapp.catalog.dto.SportDto. */
export interface SportDto {
  code: string;
  name: string;
  requiresTeam: boolean;
  defaultSquadSize: number | null;
}

/** Espelha com.sportsapp.catalog.dto.AgeCategoryDto. */
export interface AgeCategoryDto {
  code: string;
  label: string;
  minAge: number | null;
  maxAge: number | null;
}
