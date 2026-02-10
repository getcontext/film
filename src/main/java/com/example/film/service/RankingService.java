// src/main/java/com/example/film/service/RankingService.java
package com.example.film.service;

import com.example.film.domain.Availability;
import com.example.film.domain.Film;
import org.springframework.stereotype.Service;

@Service
public class RankingService {

    /**
     * Calculates the ranking for a given film according to WF3.
     * The method is pure – it does **not** persist the result.
     */
    public int calculateRanking(Film film) {
        // 1) small film → 100 (overrides everything else)
        if (Boolean.TRUE.equals(film.getIsSmall())) {
            return 100;
        }

        int rank = 0;

        // 2) Polish production → +200 (both 0 and 1)
        if (film.getProductionType() != null && film.getProductionType() <= 1) {
            rank += 200;
        }

        // 3) Available on Netflix → -50
        if (film.getAvailability() != null && film.getAvailability()[0].equals(Availability.NETFLIX.toString())) {
            rank -= 50;
        }

        // 4) User rating = "wybitny" → +100
        if ("wybitny".equalsIgnoreCase(film.getUserRating())) {
            rank += 100;
        }

        return rank;
    }

    /**
     * Persists the calculated ranking – called after any change that can affect it.
     */
    public void updateRanking(Film film) {
        int newRank = calculateRanking(film);
        film.setRanking(newRank);
    }
}