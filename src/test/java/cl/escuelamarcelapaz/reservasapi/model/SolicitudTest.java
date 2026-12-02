package cl.escuelamarcelapaz.reservasapi.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import cl.escuelamarcelapaz.reservasapi.dto.SolicitudRequest;

class SolicitudTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void initializeValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    void acceptsAReservationWithTheFieldsSentByTheApp() {
        SolicitudRequest solicitud = validRequest();

        assertTrue(validator.validate(solicitud).isEmpty());
    }

    @Test
    void rejectsMissingReservationFieldsAndInvalidValues() {
        SolicitudRequest solicitud = new SolicitudRequest("", " ", "26-11-2026", "25:90", "10:00",
                "Reunión de curso", "5° Básico A", 0, "Ana", "Pérez", "12.345.678-5", "ana@example.com");

        assertFalse(validator.validate(solicitud).isEmpty());
    }

    @Test
    void firestoreDataUsesServerControlledInitialValues() {
        Solicitud solicitud = Solicitud.fromRequest(validRequest(), "profesor@example.com");
        solicitud.setEstado("Aprobada");
        solicitud.setTimestamp(1L);

        Map<String, Object> data = solicitud.toFirestoreMap();

        assertEquals("Pendiente", data.get("estado"));
        assertEquals("profesor@example.com", data.get("usuarioId"));
        assertEquals(false, data.get("editada"));
        assertEquals(true, data.get("vistoPorSolicitante"));
        assertTrue((Long) data.get("timestamp") > 1L);
    }

    private static SolicitudRequest validRequest() {
        return new SolicitudRequest("", "Biblioteca", "2026-11-27", "09:00", "10:00",
                "Reunión de curso", "5° Básico A", 25, "Ana", "Pérez", "12.345.678-5", "ana@example.com");
    }
}
