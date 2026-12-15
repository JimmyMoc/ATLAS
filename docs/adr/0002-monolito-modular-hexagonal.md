# ADR-0002: Monolito modular con arquitectura hexagonal por módulo

- **Estado:** Aceptada
- **Fecha:** 2026-12-14

## Contexto

ATLAS gestiona instituciones, dependencias, directorio, identidad,
catálogos y recursos. Son dominios relacionados pero con responsabilidades
distintas. Los microservicios añadirían complejidad operativa (red,
despliegue, consistencia distribuida) que no se justifica en esta etapa.

## Decisión

- Un único despliegue con módulos de negocio de fronteras estrictas:
  `iam`, `organization`, `directory`, `catalog`, `resources` y `audit`,
  más un kernel `shared` mínimo.
- Dentro de cada módulo, arquitectura hexagonal con las capas
  `api`, `domain`, `application` e `infrastructure`.
- Regla de dependencias:
    - `domain` no depende de ningún framework.
    - `application` depende solo de `domain`.
    - `infrastructure` depende de `application` y `domain`.
    - Un módulo solo puede usar el paquete `api` de otro módulo.
- Las reglas se verifican automáticamente en CI con pruebas de arquitectura.

## Consecuencias

- Despliegue y operación simples, con posibilidad de extraer módulos
  como servicios más adelante si hiciera falta.
- Requiere disciplina: sin pruebas automatizadas las fronteras se
  erosionan, por lo que forman parte del pipeline.
- La comunicación entre módulos pasa por interfaces públicas o eventos
  de dominio, nunca por acceso directo a tablas o clases internas ajenas.