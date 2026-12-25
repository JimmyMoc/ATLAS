// Importamos librerias

import { toApiError } from './problem'

export type SessionStatus = 'loading' | 'authenticated' | 'anonymous'

interface TokenResponse {
  accessToken: string
  tokenType: string
  accessTokenExpiresAt: string
}

// El access token vive SOLO aquí, en memoria. Nunca en localStorage ni
// sessionStorage: un script malicioso podría leerlos. Al recargar la página se
// pierde y se recupera con restoreSession(), usando la cookie HttpOnly.

let accessToken: string | null = null
let status: SessionStatus = 'loading'
let inFlightRefresh: Promise<boolean> | null = null
const listeners = new Set<() => void>()

function setStatus(next: SessionStatus): void {
  if (status !== next) {
    status = next
    listeners.forEach((listener) => listener())
  }
}

/** Para que los componentes de React se enteren de los cambios de sesión. */
export function subscribe(listener: () => void): () => void {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

export function getStatus(): SessionStatus {
  return status
}

export function getAccessToken(): string | null {
  return accessToken
}

function post(path: string, body?: unknown): Promise<Response> {
  const headers = new Headers()
  if (body !== undefined) {
    headers.set('Content-Type', 'application/json')
  }
  // Las cookies viajan solas hacia el mismo origen (la cookie de refresh es HttpOnly)
  return fetch(path, {
    method: 'POST',
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  })
}

/** Inicia sesión. Lanza ApiError si las credenciales no son válidas. */
async function authenticate(
  path: string,
  credentials: { email: string; password: string },
): Promise<void> {
  const response = await post(path, credentials)
  if (!response.ok) {
    throw await toApiError(response)
  }
  const data = (await response.json()) as TokenResponse
  accessToken = data.accessToken
  setStatus('authenticated')
}

/** Inicia sesión. Lanza ApiError si las credenciales no son válidas. */
export function login(email: string, password: string): Promise<void> {
  return authenticate('/api/v1/auth/login', { email, password })
}

/**
 * Crea una cuenta nueva y abre la sesión. Lanza ApiError si los datos no son
 * válidos o si el correo ya está registrado.
 */
export function register(email: string, password: string): Promise<void> {
  return authenticate('/api/v1/auth/register', { email, password })
}

async function doRefresh(): Promise<boolean> {
  try {
    const response = await post('/api/v1/auth/refresh')
    if (response.ok) {
      const data = (await response.json()) as TokenResponse
      accessToken = data.accessToken
      setStatus('authenticated')
      return true
    }
  } catch {
    // Sin red o servidor caído: se trata como «sin sesión»
  }
  accessToken = null
  setStatus('anonymous')
  return false
}

/**
 * Renueva el access token usando la cookie de refresh.
 *
 * Es de VUELO ÚNICO: si ya hay una renovación en curso, todos los que llamen
 * esperan esa misma. Es imprescindible: con rotación de tokens, dos renovaciones
 * simultáneas con la misma cookie harían que la segunda parezca una reutilización
 * y el backend revocaría toda la sesión.
 */
export function restoreSession(): Promise<boolean> {
  if (inFlightRefresh === null) {
    inFlightRefresh = doRefresh().finally(() => {
      inFlightRefresh = null
    })
  }
  return inFlightRefresh
}

/** Olvida la sesión en este navegador (no avisa al servidor). */
export function clearSession(): void {
  accessToken = null
  setStatus('anonymous')
}

/** Cierra la sesión actual. Aunque falle la red, el navegador la olvida. */
export async function logout(): Promise<void> {
  try {
    await post('/api/v1/auth/logout')
  } finally {
    clearSession()
  }
}