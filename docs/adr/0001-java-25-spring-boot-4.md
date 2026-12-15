# ADR-0001: Java 25 y Spring Boot 4.x como plataforma base

- **Estado:** Aceptada
- **Fecha:** 2026-12-14

## Contexto

ATLAS es un proyecto nuevo que debe poder mantenerse durante años. Se
necesita una versión de Java con soporte a largo plazo y un framework
en su generación vigente, para no arrancar con deuda de actualización.

## Decisión

- Java 25 (LTS).
- Spring Boot 4.x (generado con Spring Initializr, línea 4.2.0).
- Maven como herramienta de construcción.
- PostgreSQL como base de datos, con Flyway para las migraciones.
- GitHub Actions para la integración continua.

## Consecuencias

- Se evita una migración forzada en el corto plazo, al ser Java 25 una
  versión LTS.
- La documentación y los ejemplos deben corresponder a Spring Boot 4,
  Spring Security 7 y Jackson 3; muchos tutoriales antiguos ya no aplican.
- Las herramientas que leen bytecode (JaCoCo, ArchUnit, Mockito, ByteBuddy,
  Lombok, MapStruct) deben mantenerse en versiones compatibles con Java 25.
- No se usan versiones SNAPSHOT.