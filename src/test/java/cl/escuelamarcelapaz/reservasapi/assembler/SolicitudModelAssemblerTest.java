package cl.escuelamarcelapaz.reservasapi.assembler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.hateoas.EntityModel;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import cl.escuelamarcelapaz.reservasapi.dto.SolicitudDto;

class SolicitudModelAssemblerTest {
    private final SolicitudModelAssembler assembler = new SolicitudModelAssembler();

    @AfterEach
    void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void addsSelfAndCollectionLinks() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v2/solicitudes/req-123");
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        SolicitudDto dto = new SolicitudDto("req-123", "Biblioteca", "2026-11-27", "09:00", "10:00",
                "Reunión", "5° Básico A", 25, "Pendiente", "persona@example.com", "Ana", "Pérez",
                "12.345.678-5", "persona@example.com", "", false, true, 100L);

        EntityModel<SolicitudDto> model = assembler.toModel(dto);

        assertEquals("req-123", model.getContent().id());
        assertTrue(model.getLink("self").orElseThrow().getHref().endsWith("/api/v2/solicitudes/req-123"));
        assertTrue(model.getLink("solicitudes").orElseThrow().getHref().endsWith("/api/v2/solicitudes"));
    }
}
