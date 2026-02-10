package com.example.film.integration;

import com.example.film.repository.FilmRepository;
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

//import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@ExtendWith(SpringExtension.class)
@SpringBootTest
@AutoConfigureMockMvc
class FilmControllerIT {

    // 1️⃣ PostgreSQL Testcontainer (shared across all tests)
    @Container
    static PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("filmdb")
            .withUsername("postgres")
            .withPassword("postgres");

    // 2️⃣ WireMock server – will be started on a random port
    private static WireMockServer wireMockServer;

    @Autowired
    private MockMvc mockMvc;

    // Dynamic properties so Spring boots with the containers' URLs
    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("digikat.base-url", () -> wireMockServer.baseUrl());
    }

    @BeforeAll
    static void startWireMock() {
        wireMockServer = new WireMockServer(0);
        wireMockServer.start();

        wireMockServer.stubFor(WireMock.get(WireMock.urlPathEqualTo("/ranking"))
                .withQueryParam("film", WireMock.equalTo("TestFilm"))
                .willReturn(WireMock.aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("digikat/filmInfo.json")));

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

    @Test
    @DisplayName("Full stack flow – create → list → download")
    void fullWorkflow() throws Exception {
        Path tmpFile = Files.createTempFile("sample", ".txt");
        Files.writeString(tmpFile, "dummy content for integration test");

        MockMultipartFile multipart = new MockMultipartFile(
                "file",
                "sample.txt",
                MediaType.TEXT_PLAIN_VALUE,
                Files.readAllBytes(tmpFile));

        String jsonMetadata = "{\"title\":\"TestFilm\",\"director\":\"TestDirector\",\"productionYear\":2018,\"sizeBytes\":" + multipart.getSize() + "}";
        MockMultipartFile file2 = new MockMultipartFile("metadata", "metadata.txt",
                "application/json", jsonMetadata.getBytes());

        mockMvc.perform(multipart("/api/v1/films")
                    .file(multipart)
                    .file(file2)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("TestFilm")))
                .andExpect(jsonPath("$.ranking", greaterThanOrEqualTo(0)));

        mockMvc.perform(get("/api/v1/films")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sort", "ranking,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[?(@.title == 'TestFilm')]").exists());

        FilmRepository filmRepository = ApplicationContextProvider.getBean(FilmRepository.class);
        UUID filmId = filmRepository.findAll()
                .stream()
                .filter(f -> "TestFilm".equals(f.getTitle()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Created film not found in DB"))
                .getId();

        mockMvc.perform(get("/api/v1/films/{id}/download", filmId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        containsString("filename=\"sample.txt\"")))
                .andExpect(content().bytes(Files.readAllBytes(tmpFile)));
    }
}