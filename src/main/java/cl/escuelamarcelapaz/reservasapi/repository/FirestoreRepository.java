package cl.escuelamarcelapaz.reservasapi.repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;

@Repository
public class FirestoreRepository {
    private final Firestore db;

    public FirestoreRepository(Firestore db) {
        this.db = db;
    }

    public Map<String, Object> get(String collection, String id) {
        DocumentSnapshot snapshot = await(db.collection(collection).document(id).get());
        if (!snapshot.exists()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado");
        Map<String, Object> result = new LinkedHashMap<>(snapshot.getData());
        result.put("id", snapshot.getId());
        return result;
    }

    public List<Map<String, Object>> list(String collection) {
        return await(db.collection(collection).get()).getDocuments().stream().map(doc -> {
            Map<String, Object> result = new LinkedHashMap<>(doc.getData());
            result.put("id", doc.getId());
            return result;
        }).toList();
    }

    public List<Map<String, Object>> listWhere(String collection, String field, String value) {
        return await(db.collection(collection).whereEqualTo(field, value).get()).getDocuments().stream().map(doc -> {
            Map<String, Object> result = new LinkedHashMap<>(doc.getData());
            result.put("id", doc.getId());
            return result;
        }).toList();
    }

    public String create(String collection, Map<String, Object> data) {
        String id = UUID.randomUUID().toString();
        await(db.collection(collection).document(id).set(data));
        return id;
    }

    public void put(String collection, String id, Map<String, Object> data) {
        await(db.collection(collection).document(id).set(data));
    }

    public void patch(String collection, String id, Map<String, Object> data) {
        DocumentReference ref = db.collection(collection).document(id);
        if (!await(ref.get()).exists()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado");
        await(ref.update(data));
    }

    public void delete(String collection, String id) {
        DocumentReference ref = db.collection(collection).document(id);
        if (!await(ref.get()).exists()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado");
        await(ref.delete());
    }

    public void deleteExpiredResolvedRequests(long cutoff) {
        Query query = db.collection("solicitudes").whereLessThan("timestamp", cutoff);
        for (DocumentSnapshot doc : await(query.get()).getDocuments()) {
            String estado = doc.getString("estado");
            if ("Aprobada".equals(estado) || "Rechazada".equals(estado)) await(doc.getReference().delete());
        }
    }

    private static <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Operación interrumpida", e);
        } catch (ExecutionException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo acceder a Firestore", e.getCause());
        }
    }
}
