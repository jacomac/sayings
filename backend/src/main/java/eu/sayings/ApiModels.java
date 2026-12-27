package eu.sayings;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class ApiModels {
    private ApiModels() {}

    public record Language(int id, String name, long numberOfEntries) {}
    public record LanguageReference(int id, String name) {}

    public record Saying(long id, String originalText, String translatedText,
                         LanguageReference language, String meaning) {}

    public record SayingDetails(Saying saying, List<Saying> relatedSayings) {}

    public record SayingPage(List<Saying> items, long totalElements, int page, int size, int totalPages) {}

    public record CreateSaying(
            @NotBlank @Size(min = 11, max = 499) String originalText,
            @Size(max = 255) String translatedText,
            @NotNull @PositiveOrZero Integer languageId,
            @NotBlank @Size(min = 21, max = 64999) String meaning,
            @Email @Size(max = 244) String email,
            @Positive Long relatedSayingId) {
        public CreateSaying {
            originalText = strip(originalText);
            translatedText = strip(translatedText);
            meaning = strip(meaning);
            email = strip(email);
        }

        private static String strip(String value) {
            return value == null ? null : value.strip();
        }
    }
}
