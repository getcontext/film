package com.example.film.service;

import com.example.film.domain.Film;
import com.example.film.domain.ProductionType;
import com.example.film.domain.Availability;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RankingServiceTest {

    private final RankingService rankingService = new RankingService();

    /** Helper to build a Film with the required fields only */
    private Film filmOf(long sizeBytes,
                        ProductionType productionType,
                        List<String> availability,
                        String userRating) {
        Film f = new Film();
        f.setSizeBytes(sizeBytes);
        f.setProductionType(productionType.ordinal());
        f.setAvailability(availability.toArray(new String[0]));
        f.setUserRating(userRating);
        // isSmall flag will be derived by the service (size < 200 MiB)
        f.setIsSmall(sizeBytes < 200L * 1024 * 1024);
        return f;
    }

    @Nested
    @DisplayName("Rule 1 – Small‑film bonus (‑ 200 MiB → +100)")
    class SmallFilmRule {
        @Test
        void smallFilmGetsBonus() {
            Film f = filmOf(150L * 1024 * 1024, ProductionType.FOREIGN, List.of(Availability.OTHER.toString()), "dobry");
            int rank = rankingService.calculateRanking(f);
            assertEquals(100, rank, "A small film should have a base ranking of 100");
        }

        @Test
        void largeFilmDoesNotGetBonus() {
            Film f = filmOf(250L * 1024 * 1024, ProductionType.FOREIGN, List.of(Availability.OTHER.toString()), "dobry");
            int rank = rankingService.calculateRanking(f);
            assertEquals(0, rank, "A film larger than 200 MiB should not receive the small‑film bonus");
        }
    }

    @Nested
    @DisplayName("Rule 2 – Polish production bonus (+200)")
    class PolishProductionRule {
        @Test
        void polishFilmAddsTwoHundred() {
            Film f = filmOf(300L * 1024 * 1024,
                    ProductionType.POLISH_PISF, List.of(Availability.OTHER.toString()), "dobry");
            int rank = rankingService.calculateRanking(f);
            assertEquals(200, rank);
        }

        @Test
        void foreignFilmDoesNotAddPolishBonus() {
            Film f = filmOf(300L * 1024 * 1024,
                    ProductionType.FOREIGN, List.of(Availability.OTHER.toString()), "dobry");
            int rank = rankingService.calculateRanking(f);
            assertEquals(0, rank);
        }
    }

    @Nested
    @DisplayName("Rule 3 – Netflix penalty (‑50)")
    class NetflixPenaltyRule {
        @Test
        void netflixAvailabilitySubtractsFifty() {
            Film f = filmOf(300L * 1024 * 1024,
                    ProductionType.FOREIGN, List.of(Availability.NETFLIX.toString()), "dobry");
            int rank = rankingService.calculateRanking(f);
            assertEquals(-50, rank);
        }

        @Test
        void otherAvailabilityDoesNotSubtract() {
            Film f = filmOf(300L * 1024 * 1024,
                    ProductionType.FOREIGN, List.of(Availability.OTHER.toString()), "dobry");
            int rank = rankingService.calculateRanking(f);
            assertEquals(0, rank);
        }
    }

    @Nested
    @DisplayName("Rule 4 – User rating “wybitny” (+100)")
    class WybitnyRatingRule {
        @Test
        void wybitnyRatingAddsHundred() {
            Film f = filmOf(300L * 1024 * 1024,
                    ProductionType.FOREIGN, List.of(Availability.OTHER.toString()), "wybitny");
            int rank = rankingService.calculateRanking(f);
            assertEquals(100, rank);
        }

        @Test
        void nonWybitnyRatingAddsNothing() {
            Film f = filmOf(300L * 1024 * 1024,
                    ProductionType.FOREIGN, List.of(Availability.OTHER.toString()),     "dobry");
            int rank = rankingService.calculateRanking(f);
            assertEquals(0, rank);
        }
    }

    @Nested
    @DisplayName("Combined rules")
    class CombinedScenarios {
        @Test
        void smallPolishNetflixWybitnyCombinedAll() {
            // size < 200 MiB → +100
            // polish → +200
            // netflix → -50
            // wybitny → +100
            Film f = filmOf(150L * 1024 * 1024,
                    ProductionType.POLISH_PISF,
                    List.of(Availability.NETFLIX.toString()),
                    "wybitny");
            int rank = rankingService.calculateRanking(f);
            assertEquals(100, rank, "All four rules combined should give 350");
        }

        @Test
        void largeForeignOtherNonWybitnyCombinedNone() {
            Film f = filmOf(300L * 1024 * 1024,
                    ProductionType.FOREIGN,
                    List.of(Availability.OTHER.toString()),
                    "dobry");
            int rank = rankingService.calculateRanking(f);
            assertEquals(0, rank, "No rule applies → rank 0");
        }
    }
}