package com.example.film.controller;

import com.example.film.domain.Film;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/digikat")
public class DigiKatClient {

    @Autowired
    private RestTemplate restTemplate;

    @GetMapping("/{film}")
    public Film getFilm(@PathVariable String film) {
        // Make a GET request to the DigiKat API using the provided film title
        URI uri = UriComponentsBuilder.fromUriString("https://digikat.pl/ranking")
                .buildAndExpand(film)
                .toUri();
        return restTemplate.getForObject(uri, Film.class);
    }

    @PostMapping("/{film}/ranking")
    public void updateRanking(@PathVariable String film, @RequestParam int ocenaKrytykow) {
        // Make a POST request to the DigiKat API with the provided film title and user rating
        URI uri = UriComponentsBuilder.fromUriString("https://digikat.pl/ranking")
                .buildAndExpand(film)
                .toUri();
        restTemplate.postForObject(uri, ocenaKrytykow, Void.class);
    }
}
