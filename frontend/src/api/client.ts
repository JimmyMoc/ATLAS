// Importamos librerias

import { toApiError } from './problem'
import { getAccessToken, restoreSession } from './session'

function send(path: string, init: RequestInit): Promise<Response> {
  const headers = new Headers(init.headers)
  const token = getAccessToken()
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }
  return fetch(path, { ...init, headers })
}

/**
 * Petición autenticada a la API. Si el access token venció (401), intenta
 * renovarlo UNA vez y repite la petición. Lanza ApiError si falla.
 */

export async function apiFetch<T = void>(path: string, init: RequestInit = {}): Promise<T> {
  let response = await send(path, init)
  if (response.status === 401 && (await restoreSession())) {
    response = await send(path, init)
  }
  if (!response.ok) {
    throw await toApiError(response)
  }
  return response.status === 204 ? (undefined as T) : ((await response.json()) as T)
}