package com.atlas.iam.application;

/** Generador falso: tokens numerados (raw-1, raw-2...) con hash predecible. */
final class FakeRefreshTokenCodec implements RefreshTokenCodec {

    private int counter;

    @Override
    public GeneratedToken generate() {
        counter++;
        String raw = "raw-" + counter;
        return new GeneratedToken(raw, hash(raw));
    }

    @Override
    public String hash(String rawToken) {
        return "hash-of-" + rawToken;
    }
}