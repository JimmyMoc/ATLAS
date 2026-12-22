// Importamos librerias

import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App'
import { restoreSession } from './api/session'

// Al abrir la página se intenta recuperar la sesión con la cookie de refresh.
// Se hace una sola vez, fuera de React, y aun así restoreSession es de vuelo único.
void restoreSession()

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)