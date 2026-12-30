package eu.sayings;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

import static eu.sayings.ApiModels.*;

@Service
public class SayingService {
    private static final String SELECT_SAYING = """
            SELECT s.id, s.original_text, s.translated_text, s.comment,
                   l.id AS language_id, l.language
            FROM sayings s JOIN language_types l ON l.id = s.language_type
            """;
    private static final RowMapper<Saying> SAYING_MAPPER = (rs, row) -> new Saying(
            rs.getLong("id"), rs.getString("original_text"), rs.getString("translated_text"),
            new LanguageReference(rs.getInt("language_id"), rs.getString("language")),
            rs.getString("comment"));

    private final JdbcClient jdbc;
    private final CaptchaService captcha;

    public SayingService(JdbcClient jdbc, CaptchaService captcha) {
        this.jdbc = jdbc;
        this.captcha = captcha;
    }

    public List<Language> languages() {
        return jdbc.sql("""
                SELECT l.id, l.language, count(s.id) AS entries
                FROM language_types l LEFT JOIN sayings s ON s.language_type = l.id
                GROUP BY l.id, l.language ORDER BY l.language
                """).query((rs, row) -> new Language(
                rs.getInt("id"), rs.getString("language"), rs.getLong("entries"))).list();
    }

    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public SayingPage search(String query, Set<Integer> languageIds, int page, int size, String sort) {
        if (page < 0 || page > 1_000_000 || size < 1 || size > 100) {
            throw badRequest("Page must be 0-1000000 and size must be 1-100.");
        }
        if (query.length() > 499) {
            throw badRequest("Search text must be at most 499 characters.");
        }
        if (!sort.equals("alphabetical") && !sort.equals("latest")) {
            throw badRequest("Sort must be alphabetical or latest.");
        }
        if (!languageIds.isEmpty() && jdbc.sql("SELECT count(*) FROM language_types WHERE id IN (:ids)")
                .param("ids", languageIds).query(Integer.class).single() != languageIds.size()) {
            throw badRequest("Select available languages.");
        }
        String pattern = "%" + query.strip().replace("\\", "\\\\")
                .replace("%", "\\%").replace("_", "\\_") + "%";
        String where = """
                WHERE (s.original_text ILIKE :query OR s.translated_text ILIKE :query)
                """ + (languageIds.isEmpty() ? "" : " AND s.language_type IN (:languageIds)");
        var countQuery = jdbc.sql("SELECT count(*) FROM sayings s " + where).param("query", pattern);
        var itemsQuery = jdbc.sql(SELECT_SAYING + where
                + (sort.equals("latest") ? " ORDER BY s.id DESC" : " ORDER BY lower(s.original_text), s.id")
                + " LIMIT :size OFFSET :offset")
                .param("query", pattern).param("size", size).param("offset", (long) page * size);
        if (!languageIds.isEmpty()) {
            countQuery.param("languageIds", languageIds);
            itemsQuery.param("languageIds", languageIds);
        }
        long total = countQuery.query(Long.class).single();
        return new SayingPage(itemsQuery.query(SAYING_MAPPER).list(), total, page, size,
                (int) ((total + size - 1) / size));
    }

    public Saying get(long id) {
        return jdbc.sql(SELECT_SAYING + " WHERE s.id = :id").param("id", id)
                .query(SAYING_MAPPER).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Saying not found."));
    }

    @Transactional(readOnly = true)
    public SayingDetails details(long id) {
        Saying saying = get(id);
        List<Saying> related = jdbc.sql(SELECT_SAYING + """
                JOIN cross_connections c ON
                    (c.id_1 = :id AND c.id_2 = s.id) OR (c.id_2 = :id AND c.id_1 = s.id)
                ORDER BY lower(s.original_text), s.id
                """).param("id", id).query(SAYING_MAPPER).list();
        return new SayingDetails(saying, related);
    }

    @Transactional
    public SayingDetails create(CreateSaying request) {
        captcha.verify(request.captcha());
        Language language = requireLanguage(request.languageId());
        String translation = request.translatedText();
        if (language.name().equals("English")) {
            translation = request.originalText();
            if (translation.length() > 255) {
                throw badRequest("English sayings must be at most 255 characters.");
            }
        } else if (translation == null || translation.length() < 11) {
            throw badRequest("Provide an English translation of 11-255 characters.");
        }
        if (request.relatedSayingId() != null) {
            get(request.relatedSayingId());
        }
        long id = jdbc.sql("""
                INSERT INTO sayings (original_text, translated_text, language_type, comment, mail_editor)
                VALUES (:original, :translation, :language, :meaning, :email) RETURNING id
                """).param("original", request.originalText()).param("translation", translation)
                .param("language", language.id()).param("meaning", request.meaning())
                .param("email", request.email()).query(Long.class).single();
        if (request.relatedSayingId() != null) {
            connectPair(id, request.relatedSayingId());
        }
        return details(id);
    }

    @Transactional
    public void connect(long id, long relatedId, CaptchaSolution solution) {
        captcha.verify(solution);
        connectPair(id, relatedId);
    }

    private void connectPair(long id, long relatedId) {
        if (id == relatedId) {
            throw badRequest("A saying cannot be related to itself.");
        }
        get(id);
        get(relatedId);
        jdbc.sql("""
                INSERT INTO cross_connections (id_1, id_2) VALUES (:first, :second)
                ON CONFLICT DO NOTHING
                """).param("first", Math.min(id, relatedId)).param("second", Math.max(id, relatedId)).update();
    }

    private Language requireLanguage(int id) {
        return jdbc.sql("SELECT id, language FROM language_types WHERE id = :id").param("id", id)
                .query((rs, row) -> new Language(rs.getInt("id"), rs.getString("language"), 0))
                .optional().orElseThrow(() -> badRequest("Select an available language."));
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
