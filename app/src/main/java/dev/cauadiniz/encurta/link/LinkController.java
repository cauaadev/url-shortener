package dev.cauadiniz.encurta.link;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Instant;

@RestController
public class LinkController {

    private final LinkService service;
    private final String publicUrl;

    public LinkController(LinkService service, @Value("${app.public-url:}") String publicUrl) {
        this.service = service;
        this.publicUrl = publicUrl;
    }

    public record CreateLinkRequest(
            @NotBlank
            @Size(max = 2048)
            @Pattern(regexp = "^https?://\\S+$", message = "deve começar com http:// ou https://")
            String url) {
    }

    public record LinkResponse(String code, String shortUrl, String url, long clicks, Instant createdAt) {
    }

    @PostMapping("/api/links")
    public ResponseEntity<LinkResponse> create(@Valid @RequestBody CreateLinkRequest request) {
        Link link = service.shorten(request.url());
        URI shortUrl = shortUrlOf(link);
        return ResponseEntity.created(shortUrl).body(toResponse(link, shortUrl));
    }

    @GetMapping("/api/links/{code}")
    public ResponseEntity<LinkResponse> stats(@PathVariable String code) {
        return service.stats(code)
                .map(link -> ResponseEntity.ok(toResponse(link, shortUrlOf(link))))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{code:[a-zA-Z0-9]+}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        return service.resolve(code)
                .map(link -> ResponseEntity.status(HttpStatus.FOUND)
                        .location(URI.create(link.url())).<Void>build())
                .orElse(ResponseEntity.notFound().build());
    }

    private URI shortUrlOf(Link link) {
        UriComponentsBuilder base = publicUrl.isBlank()
                ? ServletUriComponentsBuilder.fromCurrentContextPath()
                : UriComponentsBuilder.fromUriString(publicUrl);
        return base.path("/{code}").buildAndExpand(link.code()).toUri();
    }

    private static LinkResponse toResponse(Link link, URI shortUrl) {
        return new LinkResponse(link.code(), shortUrl.toString(), link.url(), link.clicks(), link.createdAt());
    }
}
