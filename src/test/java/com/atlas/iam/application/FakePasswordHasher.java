package com.atlas.iam.application;

/** Hasher falso: rápido y predecible, solo para pruebas. */
final class FakePasswordHasher implements PasswordHasher {

    @Override
    public String hash(String rawPassword) {
        return "hashed:" + rawPassword;
    }

    @Override
    public boolean matches(String rawPassword, String storedHash) {
        return storedHash.equals("hashed:" + rawPassword);
    }
}