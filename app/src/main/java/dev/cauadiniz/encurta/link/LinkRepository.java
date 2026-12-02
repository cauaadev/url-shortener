package dev.cauadiniz.encurta.link;

import java.util.Optional;

public interface LinkRepository {

    boolean saveIfAbsent(Link link);

    Optional<Link> findByCode(String code);

    Optional<Link> registerClick(String code);
}
