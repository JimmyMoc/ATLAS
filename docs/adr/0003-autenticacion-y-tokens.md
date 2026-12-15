# ADR-0003: Autenticación propia con tokens emitidos por ATLAS

- **Estado:** Aceptada
- **Fecha:** 2026-12-14

## Contexto

ATLAS gestiona información institucional y debe autenticar usuarios por
dos vías: credenciales propias y SSO con Microsoft Entra ID. Además debe
soportar MFA. El resto de la API no debe depender de cómo entró el usuario.

## Decisión

- ATLAS emite sus propios tokens, sin importar la vía de entrada. Entra ID
  identifica; ATLAS autoriza (roles y alcances viven en la base de ATLAS).
- Access token: JWT de vida corta (10 a 15 minutos), firmado con clave
  asimétrica (RS256) y `kid` para rotación. Claims mínimos y sin datos
  personales.
- Refresh token: valor aleatorio opaco (256 bits), almacenado solo como
  hash SHA-256, con rotación en cada uso y detección de reutilización
  (se revoca toda la familia).
- Contraseñas con Argon2id; mensajes de error genéricos para evitar
  enumeración de usuarios.
- Bloqueo temporal tras intentos fallidos consecutivos.
- API sin estado (sin sesión HTTP) y con denegación por defecto.
- MFA (TOTP) y SSO se implementan en ramas posteriores, sobre este mismo
  mecanismo de tokens.

## Consecuencias

- Un solo formato de token para toda la API.
- Hay que gestionar claves de firma fuera del repositorio y su rotación.
- El refresh token exige almacenamiento y limpieza de tokens expirados.
- La seguridad queda cubierta por pruebas de integración automáticas.