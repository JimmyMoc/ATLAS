package com.atlas.iam.domain;

// Importamos librerías
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

// Usuario del sistema. Java puro
public final class User {

    private final UUID id;
    private final String email;
    private final String passwordHash;
    private final UserStatus status;
    private int failedAttempts;
    private Instant lockedUntil;
    private final Long version; // null mientras no se haya persistido

    private User(UUID id, String email, String passwordHash, UserStatus status,
                 int failedAttempts, Instant lockedUntil, Long version) {
        this.id = Objects.requireNonNull(id, "id");
        this.email = Objects.requireNonNull(email, "email");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.status = Objects.requireNonNull(status, "status");
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
        this.version = version;
    }

    /** Crea un usuario nuevo y activo. */
    public static User register(String email, String passwordHash) {
        return new User(UUID.randomUUID(), normalize(email), passwordHash,
                UserStatus.ACTIVE, 0, null, null);
    }

    /** Reconstruye un usuario ya guardado (lo usa la capa de persistencia). */
    public static User restore(UUID id, String email, String passwordHash, UserStatus status,
                               int failedAttempts, Instant lockedUntil, Long version) {
        return new User(id, email, passwordHash, status, failedAttempts, lockedUntil, version);
    }

    private static String normalize(String email) {
        String trimmed = Objects.requireNonNull(email, "email").trim();
        if (trimmed.isEmpty() || !trimmed.contains("@")) {
            throw new IllegalArgumentException("Correo inválido");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /** Solo un usuario activo y no bloqueado temporalmente puede autenticarse. */
    public boolean canAuthenticate(Instant now) {
        return status == UserStatus.ACTIVE && !isLocked(now);
    }

    /** Registra un intento fallido y bloquea temporalmente al llegar al máximo. */
    public void registerFailedLogin(Instant now, int maxAttempts, Duration lockDuration) {
        failedAttempts++;
        if (failedAttempts >= maxAttempts) {
            lockedUntil = now.plus(lockDuration);
            failedAttempts = 0;
        }
    }

    public void registerSuccessfulLogin() {
        failedAttempts = 0;
        lockedUntil = null;
    }

    public UUID id() { return id; }
    public String email() { return email; }
    public String passwordHash() { return passwordHash; }
    public UserStatus status() { return status; }
    public int failedAttempts() { return failedAttempts; }
    public Instant lockedUntil() { return lockedUntil; }
    public Long version() { return version; }
}