package dev.cauadiniz.encurta.config;

import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import dev.cauadiniz.encurta.link.FirestoreLinkRepository;
import dev.cauadiniz.encurta.link.InMemoryLinkRepository;
import dev.cauadiniz.encurta.link.LinkRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {

    @Bean
    @ConditionalOnProperty(name = "app.storage", havingValue = "memory", matchIfMissing = true)
    LinkRepository inMemoryLinkRepository() {
        return new InMemoryLinkRepository();
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(name = "app.storage", havingValue = "firestore")
    Firestore firestore(@Value("${app.firestore.project-id:}") String projectId) {
        FirestoreOptions.Builder builder = FirestoreOptions.getDefaultInstance().toBuilder();
        if (!projectId.isBlank()) {
            builder.setProjectId(projectId);
        }
        return builder.build().getService();
    }

    @Bean
    @ConditionalOnProperty(name = "app.storage", havingValue = "firestore")
    LinkRepository firestoreLinkRepository(Firestore firestore,
                                           @Value("${app.firestore.collection:links}") String collection) {
        return new FirestoreLinkRepository(firestore, collection);
    }
}
