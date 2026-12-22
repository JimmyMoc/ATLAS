// Importamos librerias

import { useSyncExternalStore } from 'react'
import { getStatus, subscribe } from '../api/session'

/** Estado de la sesión como valor de React: el componente se redibuja al cambiar. */
export function useSessionStatus() {
  return useSyncExternalStore(subscribe, getStatus)
}