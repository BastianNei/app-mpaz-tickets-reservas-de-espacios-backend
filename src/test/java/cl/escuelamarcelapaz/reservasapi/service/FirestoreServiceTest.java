package cl.escuelamarcelapaz.reservasapi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.escuelamarcelapaz.reservasapi.repository.FirestoreRepository;

@ExtendWith(MockitoExtension.class)
class FirestoreServiceTest {
    @Mock
    private FirestoreRepository repository;

    @InjectMocks
    private FirestoreService service;

    @Test
    void delegatesFilteredRequestsToRepository() {
        List<Map<String, Object>> expected = List.of(Map.of("id", "req-1"));
        when(repository.listWhere("solicitudes", "usuarioId", "persona@example.com")).thenReturn(expected);

        List<Map<String, Object>> actual = service.listWhere("solicitudes", "usuarioId", "persona@example.com");

        assertEquals(expected, actual);
        verify(repository).listWhere("solicitudes", "usuarioId", "persona@example.com");
    }
}
