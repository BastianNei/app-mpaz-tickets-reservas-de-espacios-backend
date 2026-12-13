package cl.escuelamarcelapaz.reservasapi.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import cl.escuelamarcelapaz.reservasapi.repository.FirestoreRepository;
import cl.escuelamarcelapaz.reservasapi.model.Solicitud;

@Service
public class FirestoreService {
    private final FirestoreRepository repository;

    public FirestoreService(FirestoreRepository repository) {
        this.repository = repository;
    }

    public Map<String, Object> get(String collection, String id) {
        return repository.get(collection, id);
    }

    public List<Map<String, Object>> list(String collection) {
        return repository.list(collection);
    }

    public List<Map<String, Object>> listWhere(String collection, String field, String value) {
        return repository.listWhere(collection, field, value);
    }

    public String create(String collection, Map<String, Object> data) {
        return repository.create(collection, data);
    }

    public String createSolicitud(Solicitud solicitud) {
        Map<String, Object> data = solicitud.toFirestoreMap();
        String id = solicitud.getId();
        if (id == null || id.isBlank()) return repository.create("solicitudes", data);
        repository.createIfFree("solicitudes", id, data);
        return id;
    }

    public void put(String collection, String id, Map<String, Object> data) {
        repository.put(collection, id, data);
    }

    public void patch(String collection, String id, Map<String, Object> data) {
        repository.patch(collection, id, data);
    }

    public void delete(String collection, String id) {
        repository.delete(collection, id);
    }

    public void deleteExpiredResolvedRequests(long cutoff) {
        repository.deleteExpiredResolvedRequests(cutoff);
    }
}
