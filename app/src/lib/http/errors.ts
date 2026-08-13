/** Espelha com.sportsapp.common.Problems.kt — nunca ramifique por mensagem, só por `code`. */
export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  code: string;
  fields?: Record<string, string>;
  [extra: string]: unknown;
}

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fields?: Record<string, string>;
  readonly extras: Record<string, unknown>;

  constructor(status: number, problem: ProblemDetail) {
    super(problem.detail ?? problem.title ?? "Erro inesperado.");
    this.name = "ApiError";
    this.status = status;
    this.code = problem.code ?? "UNKNOWN";
    this.fields = problem.fields;
    this.extras = problem;
  }
}

/** Falha de rede (sem resposta do servidor) — offline, timeout, DNS etc. */
export class NetworkError extends Error {
  constructor(cause?: unknown) {
    super("Falha de conexão.");
    this.name = "NetworkError";
    this.cause = cause;
  }
}
