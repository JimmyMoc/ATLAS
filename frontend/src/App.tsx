// Importamos librerias

import { useSessionStatus } from './auth/useSessionStatus'
import DashboardPage from './pages/DashboardPage'
import LoginPage from './pages/LoginPage'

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

  return status === 'authenticated' ? <DashboardPage /> : <LoginPage />
}