import type { ApiError } from '../api/problem'

/** Error de la API: mensaje, errores por campo y código de soporte. */
export default function ErrorMessage({ error }: { error: ApiError }) {
  return (
    <div role="alert" className="error">
      <p>{error.message}</p>
      {error.fieldErrors.length > 0 && (
        <ul>
          {error.fieldErrors.map((fieldError) => (
            <li key={`${fieldError.field}-${fieldError.message}`}>{fieldError.message}</li>
          ))}
        </ul>
      )}
      {error.correlationId && (
        <p className="support-code">Código de soporte: {error.correlationId}</p>
      )}
    </div>
  )
}