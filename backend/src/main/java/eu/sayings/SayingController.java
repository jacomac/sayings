package eu.sayings;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

import static eu.sayings.ApiModels.*;

@RestController
@RequestMapping("/api")
@Validated
public class SayingController {
    private final SayingService service;

    public SayingController(SayingService service) {
        this.service = service;
    }

    @GetMapping("/languages")
    public List<Language> languages() {
        return service.languages();
    }

    @GetMapping("/sayings")
    public SayingPage search(@RequestParam(defaultValue = "") String q,
                             @RequestParam(required = false) Integer languageId,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "10") int size,
                             @RequestParam(defaultValue = "alphabetical") String sort) {
        return service.search(q, languageId, page, size, sort);
    }

    @GetMapping("/sayings/{id}")
    public SayingDetails details(@PathVariable @Positive long id) {
        return service.details(id);
    }

    @PostMapping("/sayings")
    public ResponseEntity<SayingDetails> create(@Valid @RequestBody CreateSaying request) {
        SayingDetails created = service.create(request);
        return ResponseEntity.created(URI.create("/api/sayings/" + created.saying().id())).body(created);
    }

    @PutMapping("/sayings/{id}/relations/{relatedId}")
    public ResponseEntity<Void> connect(@PathVariable @Positive long id, @PathVariable @Positive long relatedId) {
        service.connect(id, relatedId);
        return ResponseEntity.noContent().build();
    }
}
