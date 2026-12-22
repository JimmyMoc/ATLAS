// Importamos librerias

import { useState, type FormEvent } from 'react'
import { ApiError } from '../api/problem'
import { login } from '../api/session'

export default function LoginPage() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await login(email, password)
      // Si sale bien, la sesión cambia y App muestra el panel
    } catch (e) {
      setError(
        e instanceof ApiError ? e : new ApiError('No se pudo conectar con el servidor.', 0),
      )
      // Por seguridad, la contraseña no se conserva tras un fallo
      setPassword('')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="card">
      <h1>ATLAS</h1>
      <p className="subtitle">Inicia sesión para continuar</p>

      <form onSubmit={handleSubmit} aria-busy={submitting}>
        <label htmlFor="email">Correo electrónico</label>
        <input
          id="email"
          type="email"
          autoComplete="username"
          required
          maxLength={320}
          value={email}
          onChange={(event) => setEmail(event.target.value)}
        />

        <label htmlFor="password">Contraseña</label>
        <input
          id="password"
          type="password"
          autoComplete="current-password"
          required
          maxLength={128}
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />

        {error && (
          <div role="alert" className="error">
            <p>{error.message}</p>
            {error.correlationId && (
              <p className="support-code">Código de soporte: {error.correlationId}</p>
            )}
          </div>
        )}

        <button type="submit" disabled={submitting}>
          {submitting ? 'Entrando…' : 'Entrar'}
        </button>
      </form>
    </main>
  )
}