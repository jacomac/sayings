package eu.sayings;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static eu.sayings.ApiModels.*;

@Service
public class CaptchaService {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Duration LIFETIME = Duration.ofMinutes(5);
    private static final int CAPACITY = 1000;
    private final Map<String, Challenge> challenges = new HashMap<>();
    private final Clock clock;
    private final SecureRandom random;

    public CaptchaService() {
        this(Clock.systemUTC(), new SecureRandom());
    }

    CaptchaService(Clock clock, SecureRandom random) {
        this.clock = clock;
        this.random = random;
    }

    public synchronized CaptchaChallenge issue() {
        Instant now = clock.instant();
        challenges.values().removeIf(challenge -> !challenge.expiresAt().isAfter(now));
        if (challenges.size() >= CAPACITY) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many verification requests. Please try again in a few minutes.");
        }
        StringBuilder answer = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            answer.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        String id = UUID.randomUUID().toString();
        Instant expiresAt = now.plus(LIFETIME);
        String image = render(answer.toString());
        challenges.put(id, new Challenge(hash(id, answer.toString()), expiresAt));
        return new CaptchaChallenge(id, image, expiresAt);
    }

    public synchronized void verify(CaptchaSolution solution) {
        // Consume before checking so even incorrect answers cannot be retried or replayed.
        Challenge challenge = solution == null ? null : challenges.remove(solution.id());
        if (challenge == null || !challenge.expiresAt().isAfter(clock.instant())
                || solution.answer() == null
                || !MessageDigest.isEqual(challenge.answerHash(),
                    hash(solution.id(), solution.answer().strip().toUpperCase(Locale.ROOT)))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Verification failed or expired. Please solve a new image challenge.");
        }
    }

    private String render(String answer) {
        BufferedImage image = new BufferedImage(260, 90, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(new Color(246, 249, 244));
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
            graphics.setColor(new Color(184, 199, 188));
            for (int i = 0; i < 6; i++) {
                graphics.drawLine(random.nextInt(260), random.nextInt(90),
                        random.nextInt(260), random.nextInt(90));
            }
            graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 36));
            for (int i = 0; i < answer.length(); i++) {
                AffineTransform original = graphics.getTransform();
                graphics.translate(19 + i * 37, 58 + random.nextInt(9) - 4);
                graphics.rotate((random.nextInt(25) - 12) * Math.PI / 180);
                graphics.setColor(new Color(29 + random.nextInt(40), 58 + random.nextInt(40), 48));
                graphics.drawString(answer.substring(i, i + 1), 0, 0);
                graphics.setTransform(original);
            }
            graphics.setColor(new Color(130, 152, 139));
            for (int i = 0; i < 100; i++) {
                graphics.fillOval(random.nextInt(260), random.nextInt(90), 2, 2);
            }
        } finally {
            graphics.dispose();
        }
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(image, "png", output)) {
                throw new IllegalStateException("No PNG image writer is available.");
            }
            return Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not generate the verification image.", exception);
        }
    }

    private static byte[] hash(String id, String answer) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest((id + ":" + answer).getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }

    private record Challenge(byte[] answerHash, Instant expiresAt) {}
}
