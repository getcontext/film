package com.example.film.external;

import com.example.film.dto.DigiKatFilmInfo;

public interface DigiKatClient {

    /**
     * GET /ranking?film=title
     */
    DigiKatFilmInfo fetchFilmInfo(String title);

    /**
     * POST /ranking?film=title&ocenaKrytykow=score
     */
    void updateFilmRanking(String title, int criticScore);
}