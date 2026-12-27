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
                .andExpect(jsonPath("$.totalElements").value(9))
                .andExpect(jsonPath("$.items.length()").value(5))
                .andExpect(jsonPath("$.items[0].id").value(17))
                .andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(get("/api/languages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 2)].numberOfEntries").value(org.hamcrest.Matchers.contains(5)));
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
        mvc.perform(get("/api/sayings").param("q", "oil"))
                .andExpect(jsonPath("$.items[0].id").value(7));
        mvc.perform(get("/api/sayings").param("q", "oil").param("languageId", "2"))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/sayings").param("page", "1").param("size", "5").param("sort", "latest"))
                .andExpect(jsonPath("$.items.length()").value(4))
                .andExpect(jsonPath("$.items[0].id").value(8));
        mvc.perform(get("/api/sayings").param("q", "%"))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/sayings").param("q", "' OR 1=1 --"))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void createsEnglishSayingAndBidirectionalRelationWithSequenceAboveSeed() throws Exception {
        var created = service.create(new ApiModels.CreateSaying(
                "Every cloud has a silver lining.", null, 1,
                "There is something positive even in a difficult situation.", "someone@example.org", 1L, freshCaptcha()));
        long id = created.saying().id();
        assertThat(id).isGreaterThan(17);
        assertThat(created.saying().translatedText()).isEqualTo(created.saying().originalText());
        assertThat(created.relatedSayings()).extracting(ApiModels.Saying::id).containsExactly(1L);
        mvc.perform(get("/api/sayings/1"))
                .andExpect(jsonPath("$.relatedSayings[0].id").value(id));
        mvc.perform(put("/api/sayings/{id}/relations/1", id).contentType("application/json").content(captchaJson()))
                .andExpect(status().isNoContent());
        mvc.perform(put("/api/sayings/1/relations/{id}", id).contentType("application/json").content(captchaJson()))
                .andExpect(status().isNoContent());
        assertThat(jdbc.sql("SELECT count(*) FROM cross_connections").query(Long.class).single()).isEqualTo(1);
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
        assertThat(jdbc.sql("SELECT count(*) FROM sayings").query(Long.class).single()).isEqualTo(9);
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
        assertThat(jdbc.sql("SELECT count(*) FROM sayings").query(Long.class).single()).isEqualTo(9);
        String valid = withCaptcha(contribution);
        mvc.perform(post("/api/sayings").contentType("application/json").content(valid))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/sayings").contentType("application/json").content(valid))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.sql("SELECT count(*) FROM sayings").query(Long.class).single()).isEqualTo(10);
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
        assertThat(jdbc.sql("SELECT count(*) FROM sayings").query(Long.class).single()).isEqualTo(10);
    }
}
