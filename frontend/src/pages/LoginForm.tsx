import { useState, type FormEvent } from 'react'
import ErrorMessage from '../components/ErrorMessage'
import { ApiError } from '../api/problem'
import { login } from '../api/session'

export default function LoginForm() {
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
    <form onSubmit={handleSubmit} aria-busy={submitting}>
      <label htmlFor="login-email">Correo electrónico</label>
      <input
        id="login-email"
        type="email"
        autoComplete="username"
        required
        maxLength={320}
        value={email}
        onChange={(event) => setEmail(event.target.value)}
      />

      <label htmlFor="login-password">Contraseña</label>
      <input
        id="login-password"
        type="password"
        autoComplete="current-password"
        required
        maxLength={128}
        value={password}
        onChange={(event) => setPassword(event.target.value)}
      />

      {error && <ErrorMessage error={error} />}

      <button type="submit" disabled={submitting}>
        {submitting ? 'Entrando…' : 'Entrar'}
      </button>
    </form>
  )
}