import { useState } from 'react'
import LoginForm from './LoginForm'
import RegisterForm from './RegisterForm'

type Mode = 'login' | 'register'

/** Pantalla inicial: «Iniciar sesión» o «Crear cuenta». */
export default function AuthPage() {
  const [mode, setMode] = useState<Mode>('login')

  return (
    <main className="card">
      <h1>ATLAS</h1>

      <div className="tabs" role="group" aria-label="Acceso">
        <button type="button" aria-pressed={mode === 'login'} onClick={() => setMode('login')}>
          Iniciar sesión
        </button>
        <button
          type="button"
          aria-pressed={mode === 'register'}
          onClick={() => setMode('register')}
        >
          Crear cuenta
        </button>
      </div>

      {/* Al cambiar de pestaña el formulario se desmonta: los campos quedan vacíos */}
      {mode === 'login' ? <LoginForm /> : <RegisterForm />}
    </main>
  )
}