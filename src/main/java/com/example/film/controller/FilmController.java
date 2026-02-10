// src/main/java/com/example/film/web/FilmController.java
package com.example.film.controller;

import com.example.film.dto.*;
import com.example.film.domain.Film;
import com.example.film.service.FilmService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.*;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.validation.annotation.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.*;

import jakarta.validation.Valid;
import java.util.*;
import java.util.stream.*;

@RestController
@RequestMapping("/api/v1/films")
@RequiredArgsConstructor
@Validated                     // enables @Valid on method arguments
public class FilmController {

    private final FilmService filmService;

    /* --------------------------------------------------------------------- *
     *  CREATE – WF1
     * --------------------------------------------------------------------- */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FilmResponseDto> createFilm(
            @RequestPart("metadata") @Valid FilmCreateDto metadata,
            @RequestPart("file") MultipartFile file) {

        // ---- NFR1 – file‑size guard (also checked in service) -------------
        if (file.getSize() > 1_073_741_824L) { // 1 GB
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(null);
        }

        try {
            Film film = filmService.createFilm(metadata, file.getBytes(), file.getOriginalFilename());

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(toResponseDto(film));
        } catch (Exception ex) {
            System.err.println(ex.getMessage());
            return ResponseEntity.badRequest()
                    .body(null);
        }
    }

    /* --------------------------------------------------------------------- *
     *  READ ONE – helper for UI / debugging
     * --------------------------------------------------------------------- */
    @GetMapping("/{id}")
    public ResponseEntity<FilmResponseDto> getFilm(@PathVariable UUID id) {
        Optional<Film> opt = filmService.getFilm(id);
        return opt.map(f -> ResponseEntity.ok(toResponseDto(f)))
                  .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /* --------------------------------------------------------------------- *
     *  UPDATE – WF2 (partial or full update)
     * --------------------------------------------------------------------- */
    @PutMapping("/{id}")
    public ResponseEntity<FilmResponseDto> updateFilm(
            @PathVariable UUID id,
            @RequestBody @Valid FilmUpdateDto dto) {

        try {
            Film updated = filmService.updateFilm(id, dto);
            return ResponseEntity.ok(toResponseDto(updated));
        } catch (NoSuchElementException ex) {
            return ResponseEntity.notFound().build();
        } catch (Exception ex) {
            return ResponseEntity.badRequest().build();
        }
    }

    /* --------------------------------------------------------------------- *
     *  LIST – WF4 (paging + sorting)
     * --------------------------------------------------------------------- */
    @GetMapping
    public ResponseEntity<Page<FilmResponseDto>> listFilms(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "ranking") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction) {

        Page<Film> filmPage = filmService.listFilms(page, size, sortBy, direction);
        Page<FilmResponseDto> dtoPage = filmPage.map(this::toResponseDto);
        return ResponseEntity.ok(dtoPage);
    }

    /* --------------------------------------------------------------------- *
     *  DOWNLOAD – WF5 (binary stream)
     * --------------------------------------------------------------------- */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadFilm(@PathVariable UUID id) {
        try {
            Optional<Film> film = filmService.getFilm(id);
            byte[] data = filmService.downloadFilm(id);
            ByteArrayResource resource = new ByteArrayResource(data);

            // Build a content‑disposition header so browsers download the file
            HttpHeaders headers = new HttpHeaders();
            headers.setContentDisposition(
                    ContentDisposition.attachment()
                            .filename(film.get().getOriginalFileName())   // you can keep the original extension
                            .build());

            return ResponseEntity.ok()
                    .headers(headers)
                    .contentLength(data.length)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(resource);
        } catch (NoSuchElementException ex) {
            System.out.println(ex.getMessage());
            return ResponseEntity.notFound().build();
        } catch (Exception ex) {
            System.out.println(ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /* --------------------------------------------------------------------- *
     *  OPTIONAL – expose only the ranking for a given title
     * --------------------------------------------------------------------- */
    @GetMapping("/ranking")
    public ResponseEntity<RankingDto> getRanking(@RequestParam String title) {
        Optional<Film> opt = filmService.findByTitle(title);
        return opt.map(f -> ResponseEntity.ok(new RankingDto(f.getTitle(), f.getRanking())))
                  .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /* --------------------------------------------------------------------- *
     *  PRIVATE helpers – entity → DTO conversion
     * --------------------------------------------------------------------- */
    private FilmResponseDto toResponseDto(Film f) {
        return FilmResponseDto.builder()
                .id(f.getId())
                .title(f.getTitle())
                .director(f.getDirector())
                .productionYear(f.getProductionYear())
                .sizeBytes(f.getSizeBytes())
                .ranking(f.getRanking())
                .availability(List.of(f.getAvailability()))
                .userRating(f.getUserRating())
                .build();
    }
}