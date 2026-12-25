# ADR-0005: Registro abierto sin verificación de correo (temporal)

- **Estado:** Aceptada, temporal
- **Fecha:** 2026-12-22

## Contexto

El producto permite que cada persona cree su cuenta con correo y contraseña.
La verificación del correo requiere un servicio de envío de correos que aún
no existe, y se quiere tener el flujo de registro y acceso funcionando antes.

## Decisión

- `POST /api/v1/auth/register` crea la cuenta y devuelve la sesión
  (access token en el cuerpo y refresh token en la cookie HttpOnly del ADR-0004).
- Las cuentas nuevas no tienen ningún permiso (denegación por defecto).
- Contraseña de 12 a 128 caracteres.
- Si el correo ya está registrado se responde 409 con un mensaje genérico.
  El hash de la contraseña se calcula igualmente para igualar tiempos.

## Consecuencias

- Un 409 revela que un correo tiene cuenta. Es inherente a la entrada
  inmediata y desaparecerá cuando el registro responda siempre lo mismo y
  el resultado llegue por correo.
- Nadie confirma que el correo pertenece a quien lo registra. Esto debe
  cerrarse (verificación con token de 24 h, cuentas sin verificar que caducan
  a los 7 días, pausa entre envíos) antes de manejar datos reales.
- Una cuenta sin verificar nunca debe enlazarse con una identidad de SSO:
  de lo contrario, quien registró el correo ajeno conservaría acceso a la
  cuenta de la víctima.
- Sin límite de registros por IP: pendiente en el endurecimiento, y
  necesario antes de exponer el servicio a internet.