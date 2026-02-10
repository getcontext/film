package com.example.film.dto;

import lombok.*;

@Getter @Setter
public class FilmUpdateDto {

    private String title;
    private String director;
    private Integer productionYear;
    // any other field you want to expose for editing
}