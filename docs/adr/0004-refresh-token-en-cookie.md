# ADR-0004: Refresh token en cookie HttpOnly para clientes web

- **Estado:** Aceptada
- **Fecha:** 2026-12-18

## Contexto

El ADR-0003 dejó abierto cómo viaja el refresh token. Un cliente web que lo
guarde en localStorage o en memoria accesible expone una sesión de 30 días
a cualquier script malicioso que se cuele en la página (XSS).

## Decisión

- El refresh token se entrega en una cookie `atlas_refresh` con `HttpOnly`,
  `Secure`, `SameSite=Strict` y `Path=/api/v1/auth`. No aparece en el cuerpo
  de ninguna respuesta.
- El access token se devuelve en el cuerpo y el cliente lo conserva solo en
  memoria. Al recargar la página se obtiene uno nuevo llamando a `/refresh`.
- `login`, `refresh` y `logout` comprueban el encabezado `Origin` contra una
  lista de orígenes permitidos (CSRF). Sin `Origin` se acepta (clientes que
  no son navegadores).
- En desarrollo, el servidor de Vite reenvía `/api` al backend, de modo que
  página y API comparten origen y no hace falta CORS.
- `Secure` es configurable solo para desarrollo local: algunos navegadores no
  guardan cookies `Secure` sobre http://localhost.

## Consecuencias

- Un script malicioso en la página no puede leer el refresh token.
- Los clientes que no sean navegadores (móviles, integraciones) necesitarán
  un mecanismo propio; se decidirá cuando existan.
- Hay que mantener la lista de orígenes permitidos en cada entorno.
- El backend solo debe publicarse detrás de HTTPS fuera del desarrollo.