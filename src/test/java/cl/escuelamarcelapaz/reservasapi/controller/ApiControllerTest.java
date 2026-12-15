package cl.escuelamarcelapaz.reservasapi.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import cl.escuelamarcelapaz.reservasapi.config.JwtService;
import cl.escuelamarcelapaz.reservasapi.dto.LoginRequest;
import cl.escuelamarcelapaz.reservasapi.dto.RegistroUsuarioRequest;
import cl.escuelamarcelapaz.reservasapi.dto.SolicitudRequest;
import cl.escuelamarcelapaz.reservasapi.model.Solicitud;
import cl.escuelamarcelapaz.reservasapi.service.FirestoreService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ApiControllerTest {
    @Mock private FirestoreService firestore;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @InjectMocks private ApiController controller;

    @BeforeEach
    void authenticateAsApplicant() {
        setRole("SOLICITANTE");
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registraUsuarioNuevoConCorreoNormalizadoYContrasenaHasheada() {
        when(firestore.get("usuarios", "ana@gmail.com"))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        when(passwordEncoder.encode("ClaveSegura12!")).thenReturn("$2b$hashed");

        Map<String, Object> result = controller.register(validRegistration(" ANA@GMAIL.COM "));

        assertEquals("ana@gmail.com", result.get("id"));
        assertFalse(result.containsKey("password"));
        verify(firestore).put(eq("usuarios"), eq("ana@gmail.com"),
                argThat(user -> "$2b$hashed".equals(user.get("password"))));
    }

    @Test
    void rechazaCorreoDuplicadoAlRegistrar() {
        when(firestore.get("usuarios", "ana@gmail.com")).thenReturn(Map.of("email", "ana@gmail.com"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.register(validRegistration("ana@gmail.com")));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(firestore, never()).put(eq("usuarios"), anyString(), anyMap());
    }

    @Test
    void rechazaRutInvalidoAlRegistrar() {
        RegistroUsuarioRequest request = new RegistroUsuarioRequest(
                "Ana", "Pérez", "12.345.678-4", "ana@gmail.com", "ClaveSegura12!");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.register(request));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void iniciaSesionYDevuelveUsuarioYJwtSiContrasenaCoincide() {
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("password", "$2b$hashed");
        user.put("role", "SOLICITANTE");
        user.put("firstName", "Ana");
        when(firestore.get("usuarios", "ana@gmail.com")).thenReturn(user);
        when(passwordEncoder.matches("ClaveSegura12!", "$2b$hashed")).thenReturn(true);
        when(jwtService.issue("ana@gmail.com", "SOLICITANTE")).thenReturn("jwt-test");

        Map<String, Object> result = controller.login(new LoginRequest(" ANA@GMAIL.COM ", "ClaveSegura12!"));

        assertEquals("jwt-test", result.get("token"));
        assertEquals("ana@gmail.com", result.get("id"));
        assertFalse(result.containsKey("password"));
    }

    @Test
    void rechazaInicioSesionConContrasenaIncorrecta() {
        when(firestore.get("usuarios", "ana@gmail.com")).thenReturn(Map.of("password", "$2b$hashed"));
        when(passwordEncoder.matches("incorrecta", "$2b$hashed")).thenReturn(false);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.login(new LoginRequest("ana@gmail.com", "incorrecta")));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
    }

    @Test
    void creaReservaParaUsuarioAutenticado() {
        when(firestore.createSolicitud(any(Solicitud.class))).thenReturn("reserva-1");
        SolicitudRequest request = new SolicitudRequest("", "Biblioteca", "2026-12-25", "09:00", "10:00",
                "Reunión de curso", "5° Básico A", 25, "Ana", "Pérez", "12.345.678-5", "ana@gmail.com");

        Map<String, String> result = controller.createRequest(request, principal("ANA@GMAIL.COM"));

        assertEquals("reserva-1", result.get("id"));
        verify(firestore).createSolicitud(argThat(solicitud ->
                "ana@gmail.com".equals(solicitud.getUsuarioId())
                        && "Biblioteca".equals(solicitud.getEspacio())
                        && "Pendiente".equals(solicitud.getEstado())));
    }

    @Test
    void solicitantePuedeCancelarSuReservaPendiente() {
        when(firestore.get("solicitudes", "reserva-1"))
                .thenReturn(Map.of("usuarioId", "ana@gmail.com", "estado", "Pendiente"));

        controller.deleteRequest("reserva-1", principal("ana@gmail.com"));

        verify(firestore).delete("solicitudes", "reserva-1");
    }

    @Test
    void solicitanteNoPuedeCancelarReservaDeOtroUsuario() {
        when(firestore.get("solicitudes", "reserva-1"))
                .thenReturn(Map.of("usuarioId", "otra@gmail.com", "estado", "Pendiente"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.deleteRequest("reserva-1", principal("ana@gmail.com")));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(firestore, never()).delete("solicitudes", "reserva-1");
    }

    @Test
    void solicitantePuedeCancelarSuReservaResuelta() {
        when(firestore.get("solicitudes", "reserva-1"))
                .thenReturn(Map.of("usuarioId", "ana@gmail.com", "estado", "Aprobada"));

        controller.deleteRequest("reserva-1", principal("ana@gmail.com"));

        verify(firestore).delete("solicitudes", "reserva-1");
    }

    @Test
    void inspectoriaPuedeCancelarReservaResuelta() {
        setRole("INSPECTORIA");
        when(firestore.get("solicitudes", "reserva-1"))
                .thenReturn(Map.of("usuarioId", "ana@gmail.com", "estado", "Aprobada"));

        controller.deleteRequest("reserva-1", principal("inspectoria@colegio.cl"));

        verify(firestore).delete("solicitudes", "reserva-1");
    }

    @Test
    void guardaBloqueoDeEspacioSolicitadoPorInspectoria() {
        setRole("INSPECTORIA");
        Map<String, Object> spaces = new LinkedHashMap<>();
        spaces.put("Biblioteca", List.of(false, "Mantenimiento", "2026-12-20 a las 10:00"));

        controller.updateSpaces(spaces);

        verify(firestore).put("configuracion_espacios", "estado", spaces);
    }

    @Test
    void requiereRolDeInspectoriaParaBloquearEspacio() throws NoSuchMethodException {
        PreAuthorize preAuthorize = ApiController.class
                .getMethod("updateSpaces", Map.class)
                .getAnnotation(PreAuthorize.class);

        assertEquals("hasRole('INSPECTORIA')", preAuthorize.value());
    }

    private static RegistroUsuarioRequest validRegistration(String email) {
        return new RegistroUsuarioRequest("Ana", "Pérez", "12.345.678-5", email, "ClaveSegura12!");
    }

    private static Principal principal(String name) {
        return () -> name;
    }

    private static void setRole(String role) {
        var authentication = new UsernamePasswordAuthenticationToken("test-user", "",
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
