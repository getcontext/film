// src/main/java/com/example/film/external/impl/DigiKatRestClient.java
package com.example.film.external.impl;

import com.example.film.dto.DigiKatFilmInfo;
import com.example.film.external.DigiKatClient;
import lombok.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.*;

import java.net.URI;
import java.time.*;

@Component
@RequiredArgsConstructor
public class DigiKatRestClient implements DigiKatClient {

    private static final String BASE_URL = "https://digikat.pl";
    @Value("${digikat.base-url}")
    private String baseUrl;
//private static final String BASE_URL = "https://localhost";


    private final RestTemplate restTemplate;

    @Override
    public DigiKatFilmInfo fetchFilmInfo(String title) {
        URI uri = null;
        try {
            uri = UriComponentsBuilder.fromHttpUrl(baseUrl + "/ranking")
                    .queryParam("film", title)
                    .build()
                    .toUri();
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }

        ResponseEntity<DigiKatFilmInfo> resp = null;
        try {
            resp = restTemplate.exchange(
                    uri,
                    HttpMethod.GET,
                    null,
                    DigiKatFilmInfo.class);
        } catch (RestClientException e) {
            System.err.println(e.getMessage());
        }

        return resp.getBody();
    }

    @Override
    public void updateFilmRanking(String title, int criticScore) {
        URI uri = UriComponentsBuilder.fromHttpUrl(baseUrl + "/ranking")
                .queryParam("film", title)
                .queryParam("ocenaKrytykow", criticScore)
                .build()
                .toUri();

        HttpEntity<Integer> request = new HttpEntity<>(criticScore);
        restTemplate.exchange(uri, HttpMethod.POST, request, Void.class);
    }
}