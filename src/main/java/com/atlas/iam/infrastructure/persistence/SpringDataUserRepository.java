package com.atlas.iam.infrastructure.persistence;

// Importamos librerias
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data genera la implementación automáticamente. J
 * Es de uso interno del paquete (sin "public"): el resto de la aplicación
 * habla con UserRepository, nunca con esta interfaz.
 */

interface SpringDataUserRepository extends JpaRepository<UserJpaEntity, UUID> {

    Optional<UserJpaEntity> findByEmailIgnoreCase(String email);
}