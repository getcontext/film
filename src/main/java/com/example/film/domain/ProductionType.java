package com.example.film.domain;

/**
 * Represents the production origin of a film.
 *
 * The system distinguishes between Polish productions and foreign ones –
 * this enum is used throughout the ranking logic (Polish productions add
 * +200 points) and in the DigiKat enrichment step where the external
 * service returns a textual value that is later mapped to one of these
 * constants.
 */
public enum ProductionType {
    POLISH_PISF,
    POLISH_OTHER,
    FOREIGN;
}
