/** Espelha com.sportsapp.voting.dto.CastVoteRequest. */
export interface CastVoteRequest {
  targetUserId: string;
  /** 1.0 a 10.0. */
  score: number;
  /** Só aceito se quem vota está votando como técnico. */
  comment?: string;
}

/** Espelha com.sportsapp.voting.dto.MatchRatingSummaryDto. */
export interface MatchRatingSummaryDto {
  userId: string;
  /** null até o quórum de colegas ser atingido. */
  peerAvg: number | null;
  peerVoteCount: number;
  coachScore: number | null;
  coachComment: string | null;
  weightedAvg: number | null;
  totalWeight: number;
  quorumReached: boolean;
}
