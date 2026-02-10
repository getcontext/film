// src/main/java/com/example/film/dto/FilmCreateDto.java
package com.example.film.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter
public class FilmCreateDto {

    @NotBlank @Size(max = 300)
    private String title;

    @Size(max = 200)
    private String director;

    @PositiveOrZero
    private Integer productionYear;

    /** size of the uploaded file (bytes) – validated in controller */
    @NotNull
    private Long sizeBytes;
}