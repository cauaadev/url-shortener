package dev.cauadiniz.encurta.link;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryLinkRepository implements LinkRepository {

    private final Map<String, Link> links = new ConcurrentHashMap<>();

    @Override
    public boolean saveIfAbsent(Link link) {
        return links.putIfAbsent(link.code(), link) == null;
    }

    @Override
    public Optional<Link> findByCode(String code) {
        return Optional.ofNullable(links.get(code));
    }

    @Override
    public Optional<Link> registerClick(String code) {
        return Optional.ofNullable(links.computeIfPresent(code, (k, link) -> link.withOneMoreClick()));
    }
}
