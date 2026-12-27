package eu.sayings;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class CaptchaServiceTest {
    private final Clock clock = mock(Clock.class);
    private final SecureRandom random = mock(SecureRandom.class);
    private final Instant now = Instant.parse("2026-12-27T16:00:00Z");

    private CaptchaService service() {
        when(clock.instant()).thenReturn(now);
        when(random.nextInt(anyInt())).thenReturn(0);
        return new CaptchaService(clock, random);
    }

    @Test
    void createsPngAndAcceptsCaseInsensitiveAnswerOnlyOnce() throws Exception {
        CaptchaService service = service();
        var challenge = service.issue();
        var image = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(challenge.imageBase64())));
        assertThat(image.getWidth()).isEqualTo(260);
        assertThat(image.getHeight()).isEqualTo(90);
        service.verify(new ApiModels.CaptchaSolution(challenge.id(), "aaaaaa"));
        assertThatThrownBy(() -> service.verify(new ApiModels.CaptchaSolution(challenge.id(), "AAAAAA")))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void rejectsExpiredIncorrectAndUnknownChallenges() {
        CaptchaService service = service();
        var incorrect = service.issue();
        assertThatThrownBy(() -> service.verify(new ApiModels.CaptchaSolution(incorrect.id(), "BBBBBB")))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.verify(new ApiModels.CaptchaSolution(incorrect.id(), "AAAAAA")))
                .isInstanceOf(ResponseStatusException.class);
        var expired = service.issue();
        when(clock.instant()).thenReturn(now.plusSeconds(300));
        assertThatThrownBy(() -> service.verify(new ApiModels.CaptchaSolution(expired.id(), "AAAAAA")))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.verify(new ApiModels.CaptchaSolution("unknown", "AAAAAA")))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void concurrentAttemptsCannotReuseTheSameChallenge() throws Exception {
        CaptchaService service = service();
        var challenge = service.issue();
        Callable<Boolean> attempt = () -> {
            try {
                service.verify(new ApiModels.CaptchaSolution(challenge.id(), "AAAAAA"));
                return true;
            } catch (ResponseStatusException expected) {
                return false;
            }
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var results = executor.invokeAll(List.of(attempt, attempt));
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(true, false);
        }
    }

    @Test
    void limitsOutstandingChallengesAndReclaimsExpiredCapacity() {
        CaptchaService service = service();
        for (int i = 0; i < 1000; i++) {
            service.issue();
        }
        assertThatThrownBy(service::issue).isInstanceOfSatisfying(ResponseStatusException.class,
                exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        when(clock.instant()).thenReturn(now.plusSeconds(300));
        assertThat(service.issue()).isNotNull();
    }
}
