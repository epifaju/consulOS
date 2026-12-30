package com.consulos.usager.doublon;

import com.consulos.auth.TestRedisConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestRedisConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class UsagerDoublonSearchIT {

    private static final UUID NO_EXCLUDE = UUID.fromString("00000000-0000-0000-0000-000000000000");
    private static final LocalDate RECETTE_BIRTH = LocalDate.of(1988, 4, 12);
    private static final String PREFIX = "IT-DBL-";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("consulos_test")
            .withUsername("consulos")
            .withPassword("consulos_test");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UsagerDoublonCandidateRepository candidateRepository;

    private String agentToken;
    private UUID gnbOrgId;
    private UUID senOrgId;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.port", () -> 6370);
    }

    @BeforeEach
    void setUp() throws Exception {
        cleanupFixtures();
        gnbOrgId = organisationId("GNB-FR");
        senOrgId = organisationId("SEN-FR");
        agentToken = login("agent@consulos.local", "Admin1234!");
    }

    @AfterEach
    void tearDown() {
        cleanupFixtures();
    }

    @Test
    void search_recetteNomDateNationalite_returns200WithoutSqlParamError() throws Exception {
        UUID matchId = insertUsager(gnbOrgId, uniqueNumero("001"),
                "ItRecetteNom", "Awa", RECETTE_BIRTH, "GNB");

        MvcResult result = mockMvc.perform(post("/usagers/doublons/search")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom":"ItRecetteNom",
                                  "prenom":"Awa",
                                  "dateNaissance":"1988-04-12",
                                  "nationalite":"GNB"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("$3");
        assertThat(body.toLowerCase()).doesNotContain("could not determine data type");
        assertThat(similaireIds(body)).contains(matchId.toString());
    }

    @Test
    void search_nullDateWithNationalite_returnsFuzzyMatch() throws Exception {
        UUID matchId = insertUsager(gnbOrgId, uniqueNumero("002"),
                "ItSansDateNom", "Fatou", null, "GNB");

        MvcResult result = mockMvc.perform(post("/usagers/doublons/search")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom":"ItSansDateNo",
                                  "prenom":"Fatou",
                                  "nationalite":"GNB"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        assertThat(similaireIds(result.getResponse().getContentAsString()))
                .contains(matchId.toString());

        List<UUID> repoHits = candidateRepository.findFuzzyGuardCandidates(
                gnbOrgId, null, "GNB", false, true, NO_EXCLUDE)
                .stream()
                .map(u -> u.getId())
                .toList();
        assertThat(repoHits).contains(matchId);
    }

    @Test
    void search_nullNationaliteWithDate_returnsFuzzyMatch() throws Exception {
        UUID matchId = insertUsager(gnbOrgId, uniqueNumero("003"),
                "ItSansNatNom", "Ibrahima", LocalDate.of(1992, 3, 20), null);

        MvcResult result = mockMvc.perform(post("/usagers/doublons/search")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom":"ItSansNatNo",
                                  "prenom":"Ibrahima",
                                  "dateNaissance":"1992-03-20"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        assertThat(similaireIds(result.getResponse().getContentAsString()))
                .contains(matchId.toString());

        List<UUID> repoHits = candidateRepository.findFuzzyGuardCandidates(
                gnbOrgId, LocalDate.of(1992, 3, 20), null, true, false, NO_EXCLUDE)
                .stream()
                .map(u -> u.getId())
                .toList();
        assertThat(repoHits).contains(matchId);
    }

    @Test
    void search_homonymFromOtherOrganisation_isExcluded() throws Exception {
        UUID gnbMatchId = insertUsager(gnbOrgId, uniqueNumero("004"),
                "ItTenantNom", "Moussa", RECETTE_BIRTH, "GNB");
        UUID senHomonymId = insertUsager(senOrgId, uniqueNumero("S04"),
                "ItTenantNom", "Moussa", RECETTE_BIRTH, "GNB");

        MvcResult result = mockMvc.perform(post("/usagers/doublons/search")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom":"ItTenantNom",
                                  "prenom":"Moussa",
                                  "dateNaissance":"1988-04-12",
                                  "nationalite":"GNB"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        Set<String> ids = similaireIds(result.getResponse().getContentAsString());
        assertThat(ids).contains(gnbMatchId.toString());
        assertThat(ids).doesNotContain(senHomonymId.toString());

        List<UUID> repoHits = candidateRepository.findFuzzyGuardCandidates(
                gnbOrgId, RECETTE_BIRTH, "GNB", true, true, NO_EXCLUDE)
                .stream()
                .map(u -> u.getId())
                .toList();
        assertThat(repoHits).contains(gnbMatchId);
        assertThat(repoHits).doesNotContain(senHomonymId);
    }

    @Test
    void search_excludeId_omitsCurrentUsager() throws Exception {
        UUID selfId = insertUsager(gnbOrgId, uniqueNumero("005"),
                "ItExcludeNom", "Aminata", RECETTE_BIRTH, "GNB");
        UUID otherId = insertUsager(gnbOrgId, uniqueNumero("006"),
                "ItExcludeNom", "Aminata", RECETTE_BIRTH, "GNB");

        MvcResult withoutExclude = mockMvc.perform(post("/usagers/doublons/search")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom":"ItExcludeNom",
                                  "prenom":"Aminata",
                                  "dateNaissance":"1988-04-12",
                                  "nationalite":"GNB"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(similaireIds(withoutExclude.getResponse().getContentAsString()))
                .contains(selfId.toString(), otherId.toString());

        MvcResult withExclude = mockMvc.perform(post("/usagers/doublons/search")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom":"ItExcludeNom",
                                  "prenom":"Aminata",
                                  "dateNaissance":"1988-04-12",
                                  "nationalite":"GNB",
                                  "excludeId":"%s"
                                }
                                """.formatted(selfId)))
                .andExpect(status().isOk())
                .andReturn();

        Set<String> ids = similaireIds(withExclude.getResponse().getContentAsString());
        assertThat(ids).contains(otherId.toString());
        assertThat(ids).doesNotContain(selfId.toString());

        List<UUID> repoHits = candidateRepository.findFuzzyGuardCandidates(
                gnbOrgId, RECETTE_BIRTH, "GNB", true, true, selfId)
                .stream()
                .map(u -> u.getId())
                .toList();
        assertThat(repoHits).contains(otherId);
        assertThat(repoHits).doesNotContain(selfId);
    }

    @Test
    void search_asCaissier_forbidden() throws Exception {
        String caissierToken = login("caissier@consulos.local", "Admin1234!");

        mockMvc.perform(post("/usagers/doublons/search")
                        .header("Authorization", "Bearer " + caissierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom":"ItRecetteNom",
                                  "dateNaissance":"1988-04-12",
                                  "nationalite":"GNB"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    private UUID organisationId(String code) {
        UUID id = jdbcTemplate.queryForObject(
                "SELECT id FROM organisations WHERE code = ?",
                UUID.class,
                code
        );
        assertThat(id).isNotNull();
        return id;
    }

    private UUID insertUsager(
            UUID organisationId,
            String numero,
            String nom,
            String prenom,
            LocalDate dateNaissance,
            String nationalite
    ) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO usagers (
                    id, organisation_id, numero, nom, prenom,
                    date_naissance, nationalite, type_usager, actif
                ) VALUES (?, ?, ?, ?, ?, ?, ?, 'DIASPORA', true)
                """, id, organisationId, numero, nom, prenom, dateNaissance, nationalite);
        return id;
    }

    private String uniqueNumero(String suffix) {
        return PREFIX + suffix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private void cleanupFixtures() {
        jdbcTemplate.update("DELETE FROM usagers WHERE numero LIKE ?", PREFIX + "%");
    }

    private String login(String email, String password) throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return body.path("data").path("accessToken").asText();
    }

    private Set<String> similaireIds(String responseBody) throws Exception {
        Set<String> ids = new HashSet<>();
        JsonNode data = objectMapper.readTree(responseBody).path("data");
        if (!data.isArray()) {
            return ids;
        }
        for (JsonNode group : data) {
            JsonNode similaires = group.path("similaires");
            if (!similaires.isArray()) {
                continue;
            }
            for (JsonNode usager : similaires) {
                ids.add(usager.path("id").asText());
            }
        }
        return ids;
    }
}
