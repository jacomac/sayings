package eu.sayings;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class SayingApiTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired SayingService service;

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
                "There is something positive even in a difficult situation.", "someone@example.org", 1L));
        long id = created.saying().id();
        assertThat(id).isGreaterThan(17);
        assertThat(created.saying().translatedText()).isEqualTo(created.saying().originalText());
        assertThat(created.relatedSayings()).extracting(ApiModels.Saying::id).containsExactly(1L);
        mvc.perform(get("/api/sayings/1"))
                .andExpect(jsonPath("$.relatedSayings[0].id").value(id));
        mvc.perform(put("/api/sayings/{id}/relations/1", id)).andExpect(status().isNoContent());
        mvc.perform(put("/api/sayings/1/relations/{id}", id)).andExpect(status().isNoContent());
        assertThat(jdbc.sql("SELECT count(*) FROM cross_connections").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void validatesContributionAndReturnsCreatedResource() throws Exception {
        mvc.perform(post("/api/sayings").contentType("application/json").content("""
                {"originalText":"  A stitch in time saves nine.  ","languageId":1,
                 "meaning":"Acting promptly avoids more work later.","email":"reader@example.org"}
                """)).andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.saying.originalText").value("A stitch in time saves nine."))
                .andExpect(jsonPath("$.saying.email").doesNotExist());
        mvc.perform(post("/api/sayings").contentType("application/json").content("""
                {"originalText":"short","languageId":2,"meaning":"short","email":"not-email"}
                """)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.originalText").exists())
                .andExpect(jsonPath("$.errors.email").exists());
        mvc.perform(post("/api/sayings").contentType("application/json").content("""
                {"originalText":"Ein neues Sprichwort.","languageId":2,
                 "meaning":"This is a sufficiently long explanation."}
                """)).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsMissingRelationsWithoutInsertingSaying() throws Exception {
        mvc.perform(post("/api/sayings").contentType("application/json").content("""
                {"originalText":"This saying should not be inserted.","languageId":1,
                 "meaning":"This is a sufficiently long explanation.","relatedSayingId":99999}
                """)).andExpect(status().isNotFound());
        assertThat(jdbc.sql("SELECT count(*) FROM sayings").query(Long.class).single()).isEqualTo(9);
        mvc.perform(put("/api/sayings/1/relations/1")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/sayings/1/relations/99999")).andExpect(status().isNotFound());
    }

    @Test
    void rejectsDuplicatesAtDatabaseLevel() {
        assertThatThrownBy(() -> service.create(new ApiModels.CreateSaying(
                "A BIRD IN THE HAND IS WORTH TWO IN THE BUSH", null, 1,
                "This saying has already been contributed.", null, null)))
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
}
