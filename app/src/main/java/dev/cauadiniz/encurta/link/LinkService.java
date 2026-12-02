package dev.cauadiniz.encurta.link;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Optional;

@Service
public class LinkService {

    private static final String ALPHABET =
            "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 7;
    private static final int MAX_ATTEMPTS = 5;

    private final LinkRepository repository;
    private final SecureRandom random = new SecureRandom();

    public LinkService(LinkRepository repository) {
        this.repository = repository;
    }

    public Link shorten(String url) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            Link link = new Link(randomCode(), url, 0, Instant.now());
            if (repository.saveIfAbsent(link)) {
                return link;
            }
        }
        throw new IllegalStateException("Não foi possível gerar um código único");
    }

    public Optional<Link> resolve(String code) {
        return repository.registerClick(code);
    }

    public Optional<Link> stats(String code) {
        return repository.findByCode(code);
    }

    private String randomCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
