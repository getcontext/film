package com.example.film.repository;

import com.example.film.domain.Film;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public interface FilmRepository extends JpaRepository<Film, UUID> {

    Optional<Film> findByTitleIgnoreCase(String title);

    // sorting by ranking or size (WF4)
    Page<Film> findAll(Pageable pageable);
}