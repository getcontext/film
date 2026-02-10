package com.example.film.controller;

import com.example.film.dto.FilmCreateDto;
import com.example.film.util.ApplicationContextProvider;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
//import static org.springframework.http.codec.multipart.DefaultParts.part;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test that spins up a PostgreSQL Testcontainer and a WireMock server
 * that pretends to be the external DigiKat service.
 *
 * The test walks through the complete happy‑path:
 *   1. POST /api/v1/films (multipart) – film is created and enriched via DigiKat.
 *   2. GET  /api/v1/films – verifies the film appears in a paged list.
 *   3. GET  /api/v1/films/{id}/download – checks that the stored binary is returned.
 */
@Testcontainers
@ExtendWith(SpringExtension.class)
@SpringBootTest
@AutoConfigureMockMvc
class FilmControllerIT {

    // ---------------------------------------------------------------------
    // 1️⃣ PostgreSQL container (runs only once for the whole test class)
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("filmdb")
            .withUsername("postgres")
            .withPassword("postgres");

    // 2️⃣ WireMock server that will act as DigiKat (started in @BeforeAll)
    private static WireMockServer wireMockServer;

    @Autowired
    private MockMvc mockMvc;

    // ---------------------------------------------------------------------
    // Expose dynamic properties so @SpringBootTest uses the container values
    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        // The DigiKat client reads this property (see RestTemplateConfig); we inject the WireMock URL.
        registry.add("digikat.base-url", () -> wireMockServer.baseUrl());
    }

    // ---------------------------------------------------------------------
    @BeforeAll
    static void startWireMock() {
        // Random free port → WireMock will pick it automatically
        wireMockServer = new WireMockServer(0);
        wireMockServer.start();

        // ---------------------------------------------------------------
        // Stub for the DigiKat GET endpoint used by the service to enrich a film.
        // It returns a static JSON that lives under src/test/resources/__files/digikat/filmInfo.json
        wireMockServer.stubFor(WireMock.get(WireMock.urlPathEqualTo("/ranking"))
                .withQueryParam("film", WireMock.equalTo("TestFilm"))
                .willReturn(WireMock.aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("digikat/filmInfo.json")));

        // ---------------------------------------------------------------
        // Stub for the DigiKat POST endpoint that records the ranking update.
        wireMockServer.stubFor(WireMock.post(WireMock.urlPathEqualTo("/ranking"))
                .withQueryParam("film", WireMock.matching(".*"))
                .withQueryParam("ocenaKrytykow", WireMock.matching("\\d+"))
                .willReturn(WireMock.aResponse().withStatus(200)));
    }

    @AfterAll
    static void stopWireMock() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    // ---------------------------------------------------------------------
    @Test
    @DisplayName("Full workflow: create → list → download")
    void fullWorkflow() throws Exception {
        // ----------------------- 1️⃣ CREATE ----------------------------
        // Create a tiny temporary file that will be uploaded as the film binary.
        Path tempFile = Files.createTempFile("sample", ".txt");
        Files.writeString(tempFile, "dummy content for test");
        MockMultipartFile multipart = new MockMultipartFile(
                "file",
                "sample.txt",
                MediaType.TEXT_PLAIN_VALUE,
                Files.readAllBytes(tempFile));

        String jsonMetadata2 = "{\"title\":\"TestFilm\",\"director\":\"TestDirector\",\"productionYear\":2018,\"sizeBytes\":" + multipart.getSize() + "}";

        MockMultipartFile file2 = new MockMultipartFile("metadata", "metadata.txt",
                "application/json", jsonMetadata2.getBytes());

        FilmCreateDto metadata = new  FilmCreateDto();
        metadata.setTitle("TestFilm");
        metadata.setDirector("TestDirector");
        metadata.setProductionYear(2018);



        mockMvc.perform(multipart("/api/v1/films")
                        .file(multipart)
                                .file(file2)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("TestFilm")))
                .andExpect(jsonPath("$.ranking", greaterThanOrEqualTo(0)));

        // ----------------------- 2️⃣ LIST ----------------------------
        mockMvc.perform(get("/api/v1/films")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sort", "ranking,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[?(@.title == 'TestFilm')]", not(empty())));

        // ----------------------- 3️⃣ FIND ID --------------------------
        // Grab the generated film ID directly from the Spring context (the repository bean).
        com.example.film.repository.FilmRepository repo =
                ApplicationContextProvider.getBean(com.example.film.repository.FilmRepository.class);
        UUID filmId = repo.findAll()
                .stream()
                .filter(f -> "TestFilm".equals(f.getTitle()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Film not found after creation"))
                .getId();

        // ----------------------- 4️⃣ DOWNLOAD --------------------------
        mockMvc.perform(get("/api/v1/films/{id}/download", filmId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("filename=\"sample.txt\"")))
                .andExpect(content().bytes(Files.readAllBytes(tempFile)));
    }
}
