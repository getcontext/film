package com.example.film.service;

import com.example.film.domain.Film;
import com.example.film.dto.*;
import com.example.film.external.DigiKatClient;
import com.example.film.repository.FilmRepository;
import lombok.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.*;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class FilmService {

    private final FilmRepository filmRepository;
    private final RankingService rankingService;
    private final DigiKatClient digikatClient;

    /** WF1 – create a new film (title, director, year) */
    public Film createFilm(FilmCreateDto dto, byte[] fileContent, String originalFilename) {
        validateFileSize(fileContent.length);
        Film film = Film.builder()
                .title(dto.getTitle())
                .director(dto.getDirector())
                .productionYear(dto.getProductionYear())
                .sizeBytes((long) fileContent.length)
                .isSmall(fileContent.length < 200L * 1024 * 1024)   // <200 MB
                .createdAt(Instant.now())
                .originalFileName(originalFilename)
                .build();

        // enrich data from DigiKat (NFR2)
        try {
            enrichFromDigiKat(film);
        } catch (Exception e) {
            System.err.println("call to digikat.pl failed:" + e.getMessage());
            throw new RuntimeException("call to digikat.pl failed:", e);
        }

        // compute ranking (WF3)
        rankingService.updateRanking(film);

        // Persist first to obtain the generated UUID
        Film savedFilm = filmRepository.save(film);

        // Store the binary payload in the filestorage folder (NFR5)
        try {
            storeFile(savedFilm.getId(), fileContent);
        } catch (IOException e) {
            // If we cannot store the file we roll‑back the DB entry to keep consistency
            filmRepository.deleteById(savedFilm.getId());
            throw new RuntimeException("Failed to store film file", e);
        }

        return savedFilm;
    }

    /** WF2 – full update (any field) */
    public Film updateFilm(UUID id, FilmUpdateDto dto) {
        Film film = filmRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Film not found"));

        // apply changes (null‑checks allow partial updates)
        if (dto.getTitle() != null) film.setTitle(dto.getTitle());
        if (dto.getDirector() != null) film.setDirector(dto.getDirector());
        if (dto.getProductionYear() != null) film.setProductionYear(dto.getProductionYear());

        // after any mutable change we must recompute the ranking
        rankingService.updateRanking(film);
        return filmRepository.save(film);
    }

    /** WF4 – list with paging & sorting */
    public Page<Film> listFilms(int page, int size, String sortBy, Sort.Direction dir) {
        Sort sort = Sort.by(dir, sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        return filmRepository.findAll(pageable);
    }

    /** WF5 – download the file */
    public byte[] downloadFilm(UUID id) {
        Film film = filmRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Film not found"));

        Path path = Paths.get("filestorage", film.getId().toString());
        try {
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new RuntimeException("Unable to read film file", e);
        }
    }

    /** Helper – pulls production type, availability & user‑rating from DigiKat */
    private void enrichFromDigiKat(Film film) {
        DigiKatFilmInfo info = digikatClient.fetchFilmInfo(film.getTitle());

        // map DigiKat fields onto our entity
        film.setProductionType(info.getProdukcja().ordinal());
        film.setAvailability(info.getDostepnosc().toArray(String[]::new));
        film.setUserRating(info.getOcenaUzytkownikow());
        film.setLastUserRating(Instant.parse(info.getOstatniaAktualizacja()));
    }

    /** NFR1 – guard clause for upload / creation */
    private void validateFileSize(long bytes) {
        if (bytes > 1073741824L) {   // 1 GB
            throw new IllegalArgumentException("Maximum allowed size is 1 GB");
        }
    }

    /** Store the raw film bytes in the local `filestorage` directory. */
    private void storeFile(UUID id, byte[] content) throws IOException {
        Path dir = Paths.get("filestorage");
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
        Path filePath = dir.resolve(id.toString());
        Files.write(filePath, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public Optional<Film> getFilm(UUID id) {
        return filmRepository.findById(id);
    }

    public Optional<Film> findByTitle(String title) {
        return filmRepository.findByTitleIgnoreCase(title);
    }
}
