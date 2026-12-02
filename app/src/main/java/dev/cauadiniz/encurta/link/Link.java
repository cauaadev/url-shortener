package dev.cauadiniz.encurta.link;

import java.time.Instant;

public record Link(String code, String url, long clicks, Instant createdAt) {

    public Link withOneMoreClick() {
        return new Link(code, url, clicks + 1, createdAt);
    }
}
