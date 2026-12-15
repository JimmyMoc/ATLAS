# ATLAS

**Administración Transaccional y Local de Actores y Sistemas**

Plataforma centralizada para la gestión de instituciones, dependencias,
directorios, usuarios, roles, catálogos y recursos institucionales.

![CI](https://github.com/<tu-usuario>/atlas/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-25-orange)
![License](https://img.shields.io/badge/license-por%20definir-lightgrey)

---

## Contexto

ATLAS busca ser la fuente única de verdad sobre la estructura de una
organización: quién es quién, dónde está y qué puede hacer. Está pensado
para entornos como organismos gubernamentales, universidades, centros de
investigación e instituciones públicas, donde la gobernanza de la
información, la trazabilidad y la seguridad son requisitos de primer nivel.

## Alcance previsto

- **Instituciones y dependencias:** estructura orgánica jerárquica.
- **Directorio de actores:** personas, cargos y asignaciones.
- **Usuarios, roles y permisos:** RBAC con alcance (institución / dependencia).
- **Catálogos:** valores controlados globales y por institución.
- **Recursos institucionales:** sedes, sistemas, equipos y servicios.
- **Auditoría:** bitácora de operaciones y eventos de seguridad.
- **API REST** versionada y documentada con OpenAPI.

## Stack tecnológico

| Área | Tecnología |
|---|---|
| Lenguaje | Java 25 (LTS) |
| Framework | Spring Boot 4.x |
| Seguridad | Spring Security, JWT + Refresh Tokens |
| Base de datos | PostgreSQL |
| Migraciones | Flyway |
| Build | Maven |
| Pruebas | JUnit 5, Testcontainers |
| CI/CD | GitHub Actions |

## Principios de diseño

- **Monolito modular** con fronteras estrictas entre módulos.
- **Arquitectura hexagonal** dentro de cada módulo.
- **Seguridad por diseño:** denegación por defecto, mínimo privilegio,
  auditoría y clasificación de datos.
- **Calidad automatizada:** el pipeline verifica pruebas y reglas de
  arquitectura en cada Pull Request.

Las decisiones relevantes se documentan como ADR en [`docs/adr`](docs/adr).

## Estructura del proyecto

```
atlas/
├── .github/workflows/     # Pipelines de CI
├── docs/
│   └── adr/               # Architecture Decision Records
├── src/
│   ├── main/
│   │   ├── java/com/atlas/
│   │   │   ├── shared/        # Kernel compartido mínimo
│   │   │   ├── iam/           # Identidad, roles y tokens
│   │   │   ├── organization/  # Instituciones y dependencias
│   │   │   ├── directory/     # Actores y directorio
│   │   │   ├── catalog/       # Catálogos
│   │   │   ├── resources/     # Recursos institucionales
│   │   │   └── audit/         # Auditoría
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/  # Migraciones Flyway
│   └── test/
├── docker-compose.yml     # PostgreSQL para desarrollo local
└── pom.xml
```

## Requisitos previos

- JDK 25
- Maven 3.9+
- Docker (PostgreSQL local y Testcontainers)
- Git

## Puesta en marcha

```bash
# 1. Clonar
git clone https://github.com/JimmyMoc/atlas.git
cd atlas

# 2. Levantar PostgreSQL local
docker compose up -d

# 3. Ejecutar la aplicación
mvn spring-boot:run
```

La aplicación queda disponible en `http://localhost:8080`.

### Configuración

La configuración se toma de variables de entorno, con valores por defecto
**solo para desarrollo local**:

| Variable | Descripción | Valor local por defecto |
|---|---|---|
| `DB_URL` | URL JDBC de PostgreSQL | `jdbc:postgresql://localhost:5432/atlas` |
| `DB_USER` | Usuario de la base de datos | `atlas` |
| `DB_PASSWORD` | Contraseña de la base de datos | `atlas_dev` |

> Nunca uses los valores por defecto fuera de tu máquina local. No
> subas secretos al repositorio.

## Pruebas

```bash
mvn verify
```

Las pruebas de integración usan Testcontainers y requieren Docker activo.

## Hoja de ruta

- [x] Definición de visión y alcance
- [ ] **Fase 0:** fundaciones (estructura, CI, migraciones, pruebas base)
- [ ] **Fase 1:** IAM (autenticación, JWT, refresh tokens, roles)
- [ ] **Fase 2:** organización (instituciones y dependencias jerárquicas)
- [ ] **Fase 3:** catálogos y directorio
- [ ] **Fase 4:** recursos institucionales
- [ ] **Fase 5:** endurecimiento (RLS, cifrado de columnas, observabilidad)

## Flujo de contribución

- Ramas cortas desde `main`; `main` está protegida.
- Todo cambio entra por Pull Request con el pipeline en verde.
- Mensajes de commit según [Conventional Commits](https://www.conventionalcommits.org/)
  (`feat:`, `fix:`, `chore:`, `docs:`...).

## Seguridad

Si encuentras una vulnerabilidad, no abras un issue público. Contacta
al mantenedor de forma privada.

## Licencia

Por definir.
