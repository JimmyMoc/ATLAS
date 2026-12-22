/** Un error de campo devuelto por la validación del backend. */
export interface FieldError {
  field: string
  message: string
}

/** Error de la API en formato Problem Details (RFC 9457). */
export class ApiError extends Error {
  readonly status: number
  readonly correlationId: string | null
  readonly fieldErrors: FieldError[]

  constructor(
    message: string,
    status: number,
    correlationId: string | null = null,
    fieldErrors: FieldError[] = [],
  ) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.correlationId = correlationId
    this.fieldErrors = fieldErrors
  }
}

interface ProblemBody {
  title?: string
  detail?: string
  correlationId?: string
  errors?: FieldError[]
}

/** Convierte una respuesta de error del backend en un ApiError. */
export async function toApiError(response: Response): Promise<ApiError> {
  const headerId = response.headers.get('X-Correlation-Id')
  try {
    const problem = (await response.json()) as ProblemBody
    return new ApiError(
      problem.detail ?? problem.title ?? 'Ocurrió un error inesperado.',
      response.status,
      problem.correlationId ?? headerId,
      problem.errors ?? [],
    )
  } catch {
    // El cuerpo no era JSON (por ejemplo, un error del proxy): mensaje genérico
    return new ApiError('Ocurrió un error inesperado.', response.status, headerId)
  }
}