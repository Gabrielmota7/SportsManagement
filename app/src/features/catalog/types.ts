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

export type StatDataType = "INTEGER" | "DECIMAL" | "PERCENTAGE";
export type StatAggregation = "SUM" | "AVG" | "MAX";

/** Espelha com.sportsapp.catalog.dto.StatDefinitionDto. */
export interface StatDefinitionDto {
  code: string;
  label: string;
  dataType: StatDataType;
  aggregation: StatAggregation;
  higherIsBetter: boolean;
  isRankable: boolean;
}
