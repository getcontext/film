// src/main/java/com/example/film/dto/DigiKatFilmInfo.java
package com.example.film.dto;

import com.example.film.domain.Availability;
import com.example.film.domain.ProductionType;
import com.fasterxml.jackson.annotation.*;
import lombok.*;

import java.time.*;
import java.util.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class DigiKatFilmInfo {

    private String tytul;                       // title
    private ProductionType produkcja;                  // production type (0‑2)
    private List<String> dostepnosc;            // e.g. ["netflix","youtube"]
    private String ocenaUzytkownikow;           // mierny, dobry, wybitny
    private String ostatniaAktualizacja;        // raw text, will be parsed to Instant
}