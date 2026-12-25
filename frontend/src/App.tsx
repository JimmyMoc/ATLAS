// Importamos librerias

import { useSessionStatus } from './auth/useSessionStatus'
import AuthPage from './pages/AuthPage'
import DashboardPage from './pages/DashboardPage'

export default function App() {
  const status = useSessionStatus()

  // Al abrir la página, mientras se comprueba si hay una sesión que recuperar
  if (status === 'loading') {
    return (
      <p className="loading" role="status">
        Cargando…
      </p>
    )
  }

  return status === 'authenticated' ? <DashboardPage /> : <AuthPage />
}