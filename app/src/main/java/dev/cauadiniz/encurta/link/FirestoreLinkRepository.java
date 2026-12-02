package dev.cauadiniz.encurta.link;

import com.google.api.gax.rpc.ApiException;
import com.google.api.gax.rpc.StatusCode;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Firestore;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

public class FirestoreLinkRepository implements LinkRepository {

    private final CollectionReference collection;

    public FirestoreLinkRepository(Firestore firestore, String collectionName) {
        this.collection = firestore.collection(collectionName);
    }

    @Override
    public boolean saveIfAbsent(Link link) {
        Map<String, Object> data = Map.of(
                "url", link.url(),
                "clicks", link.clicks(),
                "createdAt", Timestamp.ofTimeSecondsAndNanos(
                        link.createdAt().getEpochSecond(), link.createdAt().getNano()));
        try {
            collection.document(link.code()).create(data).get();
            return true;
        } catch (ExecutionException e) {
            if (isAlreadyExists(e)) {
                return false;
            }
            throw new IllegalStateException("Erro ao salvar no Firestore", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Operação interrompida", e);
        }
    }

    @Override
    public Optional<Link> findByCode(String code) {
        return read(collection.document(code));
    }

    @Override
    public Optional<Link> registerClick(String code) {
        DocumentReference doc = collection.document(code);
        try {
            if (!doc.get().get().exists()) {
                return Optional.empty();
            }
            doc.update("clicks", FieldValue.increment(1)).get();
        } catch (ExecutionException e) {
            throw new IllegalStateException("Erro ao atualizar no Firestore", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Operação interrompida", e);
        }
        return read(doc);
    }

    private static boolean isAlreadyExists(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof ApiException api
                    && api.getStatusCode().getCode() == StatusCode.Code.ALREADY_EXISTS) {
                return true;
            }
            if (t instanceof StatusRuntimeException grpc
                    && grpc.getStatus().getCode() == Status.Code.ALREADY_EXISTS) {
                return true;
            }
        }
        return false;
    }

    private Optional<Link> read(DocumentReference doc) {
        try {
            DocumentSnapshot snap = doc.get().get();
            if (!snap.exists()) {
                return Optional.empty();
            }
            Timestamp ts = snap.getTimestamp("createdAt");
            Instant createdAt = ts == null ? Instant.EPOCH
                    : Instant.ofEpochSecond(ts.getSeconds(), ts.getNanos());
            Long clicks = snap.getLong("clicks");
            return Optional.of(new Link(snap.getId(), snap.getString("url"),
                    clicks == null ? 0 : clicks, createdAt));
        } catch (ExecutionException e) {
            throw new IllegalStateException("Erro ao ler do Firestore", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Operação interrompida", e);
        }
    }
}
