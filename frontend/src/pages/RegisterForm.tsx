import { useState, type FormEvent } from 'react'
import ErrorMessage from '../components/ErrorMessage'
import { ApiError } from '../api/problem'
import { register } from '../api/session'

// Mismos límites que el backend. Aquí solo sirven para responder al instante;
// la validación que cuenta es la del servidor.
const MIN_PASSWORD = 12
const MAX_PASSWORD = 128

export default function RegisterForm() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirm, setConfirm] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [localError, setLocalError] = useState<string | null>(null)
  const [error, setError] = useState<ApiError | null>(null)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setLocalError(null)

    if (password.length < MIN_PASSWORD) {
      setLocalError(`La contraseña debe tener al menos ${MIN_PASSWORD} caracteres.`)
      return
    }
    if (password !== confirm) {
      setLocalError('Las contraseñas no coinciden.')
      return
    }

    setSubmitting(true)
    try {
      await register(email, password)
      // Si sale bien, la sesión cambia y App muestra el panel
    } catch (e) {
      setError(
        e instanceof ApiError ? e : new ApiError('No se pudo conectar con el servidor.', 0),
      )
      // Por seguridad, las contraseñas no se conservan tras un fallo
      setPassword('')
      setConfirm('')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} aria-busy={submitting}>
      <label htmlFor="register-email">Correo electrónico</label>
      <input
        id="register-email"
        type="email"
        autoComplete="username"
        required
        maxLength={320}
        value={email}
        onChange={(event) => setEmail(event.target.value)}
      />

      <label htmlFor="register-password">Contraseña</label>
      <input
        id="register-password"
        type="password"
        autoComplete="new-password"
        aria-describedby="password-hint"
        required
        maxLength={MAX_PASSWORD}
        value={password}
        onChange={(event) => setPassword(event.target.value)}
      />
      <p id="password-hint" className="hint">
        Mínimo {MIN_PASSWORD} caracteres.
      </p>

      <label htmlFor="register-confirm">Confirmar contraseña</label>
      <input
        id="register-confirm"
        type="password"
        autoComplete="new-password"
        required
        maxLength={MAX_PASSWORD}
        value={confirm}
        onChange={(event) => setConfirm(event.target.value)}
      />

      {localError && (
        <div role="alert" className="error">
          <p>{localError}</p>
        </div>
      )}
      {error && <ErrorMessage error={error} />}

      <button type="submit" disabled={submitting}>
        {submitting ? 'Creando cuenta…' : 'Crear cuenta'}
      </button>
    </form>
  )
}