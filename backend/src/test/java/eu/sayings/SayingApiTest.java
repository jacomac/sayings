package eu.sayings;

import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.security.SecureRandom;
import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyInt;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
@Import(SayingApiTest.CaptchaConfiguration.class)
class SayingApiTest {
    private static final int SEEDED_SAYINGS = 2069;
    @TestConfiguration
    static class CaptchaConfiguration {
        @Bean
        @Primary
        CaptchaService testCaptcha() {
            SecureRandom random = mock(SecureRandom.class);
            when(random.nextInt(anyInt())).thenReturn(0);
            return new CaptchaService(Clock.systemUTC(), random);
        }
    }
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired SayingService service;
    @Autowired CaptchaService captcha;
    @Autowired ObjectMapper mapper;

    private ApiModels.CaptchaSolution freshCaptcha() {
        return new ApiModels.CaptchaSolution(captcha.issue().id(), "AAAAAA");
    }

    private String withCaptcha(String json) throws Exception {
        ObjectNode body = mapper.readValue(json, ObjectNode.class);
        body.set("captcha", mapper.valueToTree(freshCaptcha()));
        return mapper.writeValueAsString(body);
    }

    private String captchaJson() throws Exception {
        return mapper.writeValueAsString(freshCaptcha());
    }

    @Test
    void seedKeepsIdsDecodesEntitiesAndDoesNotExposeEmails() throws Exception {
        mvc.perform(get("/api/sayings/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saying.originalText").value("Wer anderen eine Grube gräbt, fällt selbst hinein."))
                .andExpect(jsonPath("$.saying.language.id").value(2))
                .andExpect(jsonPath("$.saying.email").doesNotExist())
                .andExpect(jsonPath("$.relatedSayings").isEmpty());
        mvc.perform(get("/api/sayings").param("sort", "latest").param("size", "5"))
                .andExpect(jsonPath("$.totalElements").value(SEEDED_SAYINGS))
                .andExpect(jsonPath("$.items.length()").value(5))
                .andExpect(jsonPath("$.items[0].id").value(
                        jdbc.sql("SELECT max(id) FROM sayings").query(Long.class).single()))
                .andExpect(jsonPath("$.totalPages").value(414));
        mvc.perform(get("/api/languages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 2)].numberOfEntries").value(org.hamcrest.Matchers.contains(85)));
        assertThat(jdbc.sql("SELECT mail_editor FROM sayings WHERE id = 10").query(String.class).single())
                .isEqualTo("d.f.mac.randal@rl.ac.uk");
    }

    @Test
    void postgresEnforcesLanguageForeignKey() {
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO sayings (original_text, translated_text, language_type)
                VALUES ('An invalid language saying', 'An invalid language saying', 999)
                """).update()).isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("foreign key");
    }

    @Test
    void searchesOriginalAndTranslationWithLanguageFilterAndStablePagination() throws Exception {
        mvc.perform(get("/api/sayings").param("q", "BÄUMEN").param("languageId", "2"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(3));
        mvc.perform(get("/api/sayings").param("q", "drunken oil"))
                .andExpect(jsonPath("$.items[0].id").value(7));
        mvc.perform(get("/api/sayings").param("q", "drunken oil").param("languageId", "2"))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/sayings").param("page", "1").param("size", "5").param("sort", "latest"))
                .andExpect(jsonPath("$.items.length()").value(5))
                .andExpect(jsonPath("$.items[0].id").value(
                        jdbc.sql("SELECT id FROM sayings ORDER BY id DESC LIMIT 1 OFFSET 5").query(Long.class).single()));
        mvc.perform(get("/api/sayings").param("q", "%"))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/sayings").param("q", "' OR 1=1 --"))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void filtersByAnySelectedLanguageBeforeCountingAndPaging() throws Exception {
        mvc.perform(get("/api/sayings").param("languageId", "11", "26", "11", "0")
                        .param("page", "1").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(142))
                .andExpect(jsonPath("$.items.length()").value(42))
                .andExpect(jsonPath("$.items[*].language.id",
                        org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.isOneOf(11, 26))));
        mvc.perform(get("/api/sayings").param("languageId", "2", "26").param("q", "drunken oil"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(7));
        mvc.perform(get("/api/sayings").param("languageId", "1", "999"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/sayings").param("languageId", "1", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createsEnglishSayingAndBidirectionalRelationWithSequenceAboveSeed() throws Exception {
        long previousMax = jdbc.sql("SELECT max(id) FROM sayings").query(Long.class).single();
        long existingConnections = jdbc.sql("SELECT count(*) FROM cross_connections").query(Long.class).single();
        var created = service.create(new ApiModels.CreateSaying(
                "Every cloud has a silver lining. (Contributor variant)", null, 1,
                "There is something positive even in a difficult situation.", "someone@example.org", 1L, freshCaptcha()));
        long id = created.saying().id();
        assertThat(id).isGreaterThan(previousMax);
        assertThat(created.saying().translatedText()).isEqualTo(created.saying().originalText());
        assertThat(created.relatedSayings()).extracting(ApiModels.Saying::id).containsExactly(1L);
        mvc.perform(get("/api/sayings/1"))
                .andExpect(jsonPath("$.relatedSayings[0].id").value(id));
        mvc.perform(put("/api/sayings/{id}/relations/1", id).contentType("application/json").content(captchaJson()))
                .andExpect(status().isNoContent());
        mvc.perform(put("/api/sayings/1/relations/{id}", id).contentType("application/json").content(captchaJson()))
                .andExpect(status().isNoContent());
        assertThat(jdbc.sql("SELECT count(*) FROM cross_connections").query(Long.class).single())
                .isEqualTo(existingConnections + 1);
    }

    @Test
    void validatesContributionAndReturnsCreatedResource() throws Exception {
        mvc.perform(post("/api/sayings").contentType("application/json").content(withCaptcha("""
                {"originalText":"  A stitch in time saves nine.  ","languageId":1,
                 "meaning":"Acting promptly avoids more work later.","email":"reader@example.org"}
                """))).andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.saying.originalText").value("A stitch in time saves nine."))
                .andExpect(jsonPath("$.saying.email").doesNotExist());
        mvc.perform(post("/api/sayings").contentType("application/json").content("""
                {"originalText":"short","languageId":2,"meaning":"short","email":"not-email"}
                """)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.originalText").exists())
                .andExpect(jsonPath("$.errors.email").exists());
        mvc.perform(post("/api/sayings").contentType("application/json").content(withCaptcha("""
                {"originalText":"Ein neues Sprichwort.","languageId":2,
                 "meaning":"This is a sufficiently long explanation."}
                """))).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsMissingRelationsWithoutInsertingSaying() throws Exception {
        mvc.perform(post("/api/sayings").contentType("application/json").content(withCaptcha("""
                {"originalText":"This saying should not be inserted.","languageId":1,
                 "meaning":"This is a sufficiently long explanation.","relatedSayingId":99999}
                """))).andExpect(status().isNotFound());
        assertThat(jdbc.sql("SELECT count(*) FROM sayings").query(Long.class).single()).isEqualTo(SEEDED_SAYINGS);
        mvc.perform(put("/api/sayings/1/relations/1").contentType("application/json").content(captchaJson()))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/sayings/1/relations/99999").contentType("application/json").content(captchaJson()))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsDuplicatesAtDatabaseLevel() {
        assertThatThrownBy(() -> service.create(new ApiModels.CreateSaying(
                "A BIRD IN THE HAND IS WORTH TWO IN THE BUSH", null, 1,
                "This saying has already been contributed.", null, null, freshCaptcha())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsInvalidSearchAndIds() throws Exception {
        mvc.perform(get("/api/sayings").param("page", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/sayings").param("size", "101")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/sayings").param("sort", "id;DROP TABLE sayings")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/sayings").param("languageId", "999")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/sayings").param("languageId", "abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/sayings/0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/sayings/99999")).andExpect(status().isNotFound());
    }

    @Test
    void requiresCaptchaForEveryWriteAndRejectsReplay() throws Exception {
        mvc.perform(get("/api/captcha")).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.imageBase64").isNotEmpty())
                .andExpect(jsonPath("$.answer").doesNotExist());
        String contribution = """
                {"originalText":"No submission without verification.","languageId":1,
                 "meaning":"A sufficiently long explanation of this saying."}
                """;
        mvc.perform(post("/api/sayings").contentType("application/json").content(contribution))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/sayings/1/relations/3")).andExpect(status().isBadRequest());
        ApiModels.CaptchaSolution challenge = freshCaptcha();
        ObjectNode body = mapper.readValue(contribution, ObjectNode.class);
        body.set("captcha", mapper.valueToTree(new ApiModels.CaptchaSolution(challenge.id(), "BBBBBB")));
        mvc.perform(post("/api/sayings").contentType("application/json").content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value(
                        "Verification failed or expired. Please solve a new image challenge."));
        body.set("captcha", mapper.valueToTree(challenge));
        mvc.perform(post("/api/sayings").contentType("application/json").content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.sql("SELECT count(*) FROM sayings").query(Long.class).single()).isEqualTo(SEEDED_SAYINGS);
        String valid = withCaptcha(contribution);
        mvc.perform(post("/api/sayings").contentType("application/json").content(valid))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/sayings").contentType("application/json").content(valid))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.sql("SELECT count(*) FROM sayings").query(Long.class).single()).isEqualTo(SEEDED_SAYINGS + 1);
    }

    @Test
    void treatsInjectionInWrittenAndSearchedTextAsLiteralData() throws Exception {
        String payload = "Robert'); DROP TABLE sayings; --";
        ObjectNode contribution = mapper.createObjectNode();
        contribution.put("originalText", payload);
        contribution.put("languageId", 1);
        contribution.put("meaning", "A quote and SQL-looking text must be stored literally.");
        contribution.set("captcha", mapper.valueToTree(freshCaptcha()));
        mvc.perform(post("/api/sayings").contentType("application/json").content(mapper.writeValueAsString(contribution)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.saying.originalText").value(payload));
        mvc.perform(get("/api/sayings").param("q", payload))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/sayings").param("languageId", "1 OR 1=1"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/sayings/not-a-number/relations/3").contentType("application/json").content(captchaJson()))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.sql("SELECT count(*) FROM sayings").query(Long.class).single()).isEqualTo(SEEDED_SAYINGS + 1);
    }

    @Test
    void seedsEightySayingsPerOfficialEuLanguageAndSeventyForNorwegianAndCatalan() {
        var officialLanguages = java.util.Set.of(
                "Bulgarian", "Croatian", "Czech", "Danish", "Dutch", "English",
                "Estonian", "Finnish", "French", "German", "Greek", "Hungarian",
                "Irish", "Italian", "Latvian", "Lithuanian", "Maltese", "Polish",
                "Portuguese", "Romanian", "Slovak", "Slovenian", "Spanish", "Swedish");
        var counts = jdbc.sql("""
                SELECT l.language, count(s.id) AS entries
                FROM language_types l
                JOIN sayings s ON s.language_type = l.id AND s.id > 17
                GROUP BY l.language
                """).query((rs, row) -> java.util.Map.entry(rs.getString("language"), rs.getInt("entries"))).list();
        assertThat(counts).hasSize(26);
        assertThat(counts).allSatisfy(entry -> {
            if (officialLanguages.contains(entry.getKey())) {
                assertThat(entry.getValue()).isEqualTo(80);
            } else {
                assertThat(entry.getKey()).isIn("Norwegian", "Catalan");
                assertThat(entry.getValue()).isEqualTo(70);
            }
        });
        assertThat(counts).extracting(java.util.Map.Entry::getKey).containsAll(officialLanguages);
        assertThat(service.languages()).extracting(ApiModels.Language::name).contains("Other", "Norwegian", "Catalan");
        assertThat(jdbc.sql("""
                SELECT count(*) FROM sayings
                WHERE id > 17 AND (length(original_text) > 499 OR length(translated_text) > 255
                    OR trim(original_text) = '' OR trim(translated_text) = '' OR trim(comment) = '')
                """).query(Long.class).single()).isZero();
        assertThat(jdbc.sql("""
                SELECT count(*) FROM sayings s WHERE s.id > 17 AND NOT EXISTS
                    (SELECT 1 FROM cross_connections c WHERE c.id_1 = s.id OR c.id_2 = s.id)
                """).query(Long.class).single()).isZero();
    }

    @Test
    void seededSayingsAreDistinctEvenIgnoringPunctuationSpacingAndCase() {
        assertThat(jdbc.sql("""
                SELECT count(DISTINCT regexp_replace(lower(original_text), '[^[:alnum:]]', '', 'g'))
                FROM sayings
                """).query(Long.class).single()).isEqualTo(SEEDED_SAYINGS);
    }

    @Test
    void correctsOnlyTheTwoMisclassifiedLegacyCatalanSayings() throws Exception {
        for (long id : new long[] {7, 8}) {
            mvc.perform(get("/api/sayings/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.saying.language.id").value(26))
                    .andExpect(jsonPath("$.saying.language.name").value("Catalan"));
        }
        mvc.perform(get("/api/sayings/9"))
                .andExpect(jsonPath("$.saying.language.id").value(6));
        mvc.perform(get("/api/languages"))
                .andExpect(jsonPath("$[?(@.id == 26)].numberOfEntries").value(org.hamcrest.Matchers.contains(72)));
    }

    @Test
    void linksNewSayingsWithDifferentMetaphorsWithoutLinkingUnrelatedThemes() {
        long english = jdbc.sql("SELECT id FROM sayings WHERE original_text = 'The apple does not fall far from the tree.'")
                .query(Long.class).single();
        long portuguese = jdbc.sql("SELECT id FROM sayings WHERE original_text = 'Filho de peixe sabe nadar.'")
                .query(Long.class).single();
        long catalan = jdbc.sql("SELECT id FROM sayings WHERE original_text = 'De tal buc, tal eixam.'")
                .query(Long.class).single();
        long maltese = jdbc.sql("SELECT id FROM sayings WHERE original_text = :text")
                .param("text", "Iż-żejt dejjem jitla' f'wiċċ l-ilma.").query(Long.class).single();
        assertThat(service.details(english).relatedSayings()).extracting(ApiModels.Saying::id)
                .contains(portuguese, catalan).doesNotContain(maltese);
        assertThat(service.details(catalan).relatedSayings()).extracting(ApiModels.Saying::id).contains(english);
    }

    @Test
    void connectsEquivalentMeaningsDespiteDifferentMetaphorsInBothDirections() {
        long english = jdbc.sql("SELECT id FROM sayings WHERE original_text = :text")
                .param("text", "Make hay while the sun shines.").query(Long.class).single();
        long german = jdbc.sql("SELECT id FROM sayings WHERE original_text = :text")
                .param("text", "Man muss das Eisen schmieden, solange es heiß ist.").query(Long.class).single();
        long french = jdbc.sql("SELECT id FROM sayings WHERE original_text = :text")
                .param("text", "Petit à petit, l'oiseau fait son nid.").query(Long.class).single();
        long germanPersistence = jdbc.sql("SELECT id FROM sayings WHERE original_text = :text")
                .param("text", "Steter Tropfen höhlt den Stein.").query(Long.class).single();
        assertThat(service.details(english).relatedSayings()).extracting(ApiModels.Saying::id).contains(german);
        assertThat(service.details(german).relatedSayings()).extracting(ApiModels.Saying::id).contains(english);
        assertThat(service.details(french).relatedSayings()).extracting(ApiModels.Saying::id).contains(germanPersistence);
        assertThat(service.details(english).relatedSayings()).extracting(ApiModels.Saying::id).doesNotContain(french);
        assertThat(jdbc.sql("""
                SELECT count(*) FROM cross_connections c
                JOIN sayings a ON a.id = c.id_1 JOIN sayings b ON b.id = c.id_2
                WHERE c.id_1 >= c.id_2 OR a.language_type = b.language_type
                """).query(Long.class).single()).isZero();
    }
}
