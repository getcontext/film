package com.example.film.dto;

import com.example.film.domain.Availability;
import lombok.*;

import java.util.*;

@Getter @Setter @Builder
public class FilmResponseDto {
    private UUID id;
    private String title;
    private String director;
    private Integer productionYear;
    private Long sizeBytes;
    private Integer ranking;
    private List<String> availability;
    private String userRating;
}