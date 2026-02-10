// src/main/java/com/example/film/dto/RankingDto.java
package com.example.film.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO used by the {@code /api/v1/films/ranking} endpoint.
 * It simply carries the film title and the calculated ranking value.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RankingDto {

    /** The film title (same as the {@code tytul} field returned by DigiKat). */
    private String title;

    /** The integer ranking calculated by {@link com.example.film.service.RankingService}. */
    private int ranking;
}