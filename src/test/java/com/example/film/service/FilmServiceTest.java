package com.example.film.service;

import com.example.film.domain.Film;
import com.example.film.domain.ProductionType;
import com.example.film.domain.Availability;
import com.example.film.dto.DigiKatFilmInfo;
import com.example.film.dto.FilmCreateDto;
import com.example.film.dto.FilmUpdateDto;
import com.example.film.external.DigiKatClient;
import com.example.film.repository.FilmRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FilmServiceTest {

    private FilmRepository filmRepository;
    private DigiKatClient digiKatClient;
    private RankingService rankingService;
    private FilmService filmService;

    @BeforeEach
    void setUp() {
        filmRepository = mock(FilmRepository.class);
        digiKatClient = mock(DigiKatClient.class);
        rankingService = new RankingService(); // pure, no mock needed
        filmService = new FilmService(filmRepository, rankingService,  digiKatClient);
    }

    @Test
    void createFilm_usesDigiKat_andPersistsWithRanking() throws Exception {
        // ---- arrange ---------------------------------------------------------
        // Mock multipart file (10 KB)
        MultipartFile multipart = mock(MultipartFile.class);
        when(multipart.getOriginalFilename()).thenReturn("sample.mp4");
        when(multipart.getSize()).thenReturn(500_000L);
        ByteBuffer buffer = ByteBuffer.allocate(Long.SIZE * 10000000);
        buffer.putLong(500_000L);
        when(multipart.getBytes()).thenReturn(buffer.array());
        when(multipart.getInputStream()).thenReturn(InputStream.nullInputStream());

        // DigiKat response stub
        DigiKatFilmInfo digikatInfo = new DigiKatFilmInfo();
        digikatInfo.setTytul("Sample");
        digikatInfo.setProdukcja(ProductionType.POLISH_PISF);
        digikatInfo.setDostepnosc(List.of(Availability.NETFLIX.toString()));
        digikatInfo.setOcenaUzytkownikow("wybitny");
        digikatInfo.setOstatniaAktualizacja("2024-01-01T12:00:00Z");
        when(digiKatClient.fetchFilmInfo("Sample")).thenReturn(digikatInfo);

        // Repository save returns the same entity with an ID
        ArgumentCaptor<Film> savedCaptor = ArgumentCaptor.forClass(Film.class);
        when(filmRepository.save(savedCaptor.capture())).thenAnswer(i -> {
            Film f = i.getArgument(0);
            f.setId(UUID.randomUUID());
            return f;
        });

        FilmCreateDto filmCreateDto = new FilmCreateDto();
        filmCreateDto.setTitle("Sample");
        filmCreateDto.setDirector("John Doe");
        filmCreateDto.setProductionYear(2023);

        // ---- act -------------------------------------------------------------
        Film result = filmService.createFilm(
                filmCreateDto,
                multipart.getBytes(),
                multipart.getOriginalFilename());

        // ---- assert ----------------------------------------------------------
        assertNotNull(result.getId(), "Film should have been assigned an ID");
        // Verify that the DigiKat client was called exactly once
        verify(digiKatClient, times(1)).fetchFilmInfo("Sample");
        // Verify ranking calculation (small? no → 0, polish +200, netflix -50, wybitny +100 = 250)
        assertEquals(250, result.getRanking(),
                "Ranking must reflect the combined rules (polish +200, netflix -50, wybitny +100)");

        // Ensure the entity persisted contains enriched fields
        Film persisted = savedCaptor.getValue();
        assertEquals(0, persisted.getProductionType(),
                "Production type should have been overwritten by DigiKat info");
        assertEquals(true, persisted.getAvailability()[0].equals(Availability.NETFLIX.toString()),
                "Availability should be overwritten by DigiKat info");
        assertEquals("wybitny", persisted.getUserRating(),
                "User rating should be overwritten by DigiKat info");
    }

    @Test
    void updateFilm_updatesOnlyProvidedFields() {
        // ---- arrange ---------------------------------------------------------
        UUID id = UUID.randomUUID();
        Film existing = new Film();
        existing.setId(id);
        existing.setTitle("Old Title");
        existing.setDirector("Old Director");
        existing.setProductionYear(2000);
        existing.setProductionType(ProductionType.POLISH_PISF.ordinal());
        existing.setAvailability(new String[]{Availability.NETFLIX.toString()});
        existing.setUserRating("wybitny");
        existing.setLastUserRating(Instant.parse("2023-01-01T12:00:00Z"));
        existing.setIsSmall(false);
        existing.setSizeBytes(500_000L);

        when(filmRepository.findById(id)).thenReturn(Optional.of(existing));
        when(filmRepository.save(any(Film.class))).thenAnswer(i -> i.getArgument(0));

        FilmUpdateDto filmUpdateDto = new FilmUpdateDto();
        filmUpdateDto.setTitle("New Title");
        filmUpdateDto.setDirector("New Director");
        filmUpdateDto.setProductionYear(2023);
        // ---- act -------------------------------------------------------------
        filmService.updateFilm(id,
                filmUpdateDto);                    // lastUserRating unchanged

        // ---- assert ----------------------------------------------------------
        // Capture the saved entity
        ArgumentCaptor<Film> captor = ArgumentCaptor.forClass(Film.class);
        verify(filmRepository).save(captor.capture());
        Film saved = captor.getValue();

        assertEquals("New Title", saved.getTitle());
        assertEquals("New Director", saved.getDirector());
        assertEquals(2023, saved.getProductionYear()); // unchanged
        assertEquals("wybitny", saved.getUserRating());        // changed
        assertEquals(250, saved.getRanking());
    }
}