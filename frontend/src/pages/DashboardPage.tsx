// Importamos librerias

import { useState } from 'react'
import { apiFetch } from '../api/client'
import { ApiError } from '../api/problem'
import { clearSession, logout } from '../api/session'

export default function DashboardPage() {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)

  async function run(action: () => Promise<void>) {
    setBusy(true)
    setError(null)
    try {
      await action()
    } catch (e) {
      setError(
        e instanceof ApiError ? e : new ApiError('No se pudo conectar con el servidor.', 0),
      )
      setBusy(false)
    }
  }

  // Cierra todas las sesiones del usuario: es una llamada autenticada (con reintento
  // si el access token venció) y después este navegador olvida la suya.
  async function logoutEverywhere() {
    await apiFetch('/api/v1/auth/logout-all', { method: 'POST' })
    clearSession()
  }

  return (
    <main className="card">
      <h1>ATLAS</h1>
      <p className="subtitle">Sesión iniciada</p>
      <p>
        Esta es la base de la aplicación. Aquí irán las instituciones, dependencias y el
        directorio a medida que existan en el backend.
      </p>

      {error && (
        <div role="alert" className="error">
          <p>{error.message}</p>
          {error.correlationId && (
            <p className="support-code">Código de soporte: {error.correlationId}</p>
          )}
        </div>
      )}

      <div className="actions">
        <button type="button" disabled={busy} onClick={() => run(logout)}>
          Cerrar sesión
        </button>
        <button type="button" className="secondary" disabled={busy} onClick={() => run(logoutEverywhere)}>
          Cerrar todas mis sesiones
        </button>
      </div>
    </main>
  )
}