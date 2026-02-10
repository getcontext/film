package com.example.film.domain;

/**
 * Represents where a film is available for streaming.
 *
 * <p>Only the values required by the functional requirements and the DigiKat
 * API are modelled.  The enum is stored as a {@code VARCHAR} column in the
 * database (see the {@code @Enumerated(EnumType.STRING)} annotation on the
 * {@link com.example.film.domain.Film} entity).
 *
 * <p>For convenience a static conversion method {@link #fromExternal(String)}
 * is provided – it maps the strings returned by DigiKat (e.g. “Netflix”,
 * “HBO”, “Inny”) to the appropriate enum constant.
 */
public enum Availability {
    NETFLIX,
    OTHER;   // any non‑Netflix platform (HBO, Amazon, etc.)

    /**
     * Convert a raw string (as supplied by DigiKat) to an {@code Availability}
     * value.
     *
     * @param external the platform name received from DigiKat
     * @return the matching {@code Availability} constant, or {@code null}
     *         if the value cannot be interpreted
     */
    public static Availability fromExternal(String external) {
        if (external == null) {
            return null;
        }
        String normalized = external.trim().toUpperCase();
        if (normalized.equals("NETFLIX")) {
            return NETFLIX;
        }
        // Anything that is not Netflix is treated as OTHER.
        // This keeps the model simple while still satisfying the ranking rule.
        return OTHER;
    }
}