package cl.escuelamarcelapaz.reservasapi.controller;

import cl.escuelamarcelapaz.reservasapi.dto.LoginRequest;
import cl.escuelamarcelapaz.reservasapi.dto.RegistroUsuarioRequest;
import cl.escuelamarcelapaz.reservasapi.dto.SolicitudRequest;
import cl.escuelamarcelapaz.reservasapi.model.Solicitud;
import cl.escuelamarcelapaz.reservasapi.service.FirestoreService;
import cl.escuelamarcelapaz.reservasapi.config.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.security.Principal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import com.google.cloud.storage.StorageOptions;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class ApiController {
    private final FirestoreService firestore;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    @org.springframework.beans.factory.annotation.Value("${firebase.storage-bucket:}")
    private String storageBucket;
    // Render define RENDER_EXTERNAL_URL automáticamente
    @org.springframework.beans.factory.annotation.Value("${RENDER_EXTERNAL_URL:https://app-mpaz-tickets-reservas-de-espacios.onrender.com}")
    private String urlPublica;
    private static final int TAMANO_PARTE = 700_000;

    public ApiController(FirestoreService firestore, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.firestore = firestore;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "ok", "service", "reservas-api"); }

    @PostMapping("/usuarios/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@Valid @RequestBody RegistroUsuarioRequest request) {
        String email = normalize(request.email());
        if (!email.endsWith("@gmail.com")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El correo debe ser @gmail.com");
        if (!validRut(request.rut())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "RUT inválido");
        String password = request.password();
        if (password.length() < 8 || password.chars().noneMatch(Character::isUpperCase)
                || password.chars().filter(Character::isDigit).count() < 2
                || password.chars().allMatch(Character::isLetterOrDigit)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña no cumple los requisitos");
        }
        try { firestore.get("usuarios", email); throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado"); }
        catch (ResponseStatusException e) { if (e.getStatusCode() != HttpStatus.NOT_FOUND) throw e; }

        Map<String, Object> user = new LinkedHashMap<>();
        user.put("username", email);
        user.put("firstName", request.firstName().trim());
        user.put("lastName", request.lastName().trim());
        user.put("rut", request.rut().trim());
        user.put("email", email);
        user.put("password", passwordEncoder.encode(request.password()));
        user.put("role", "SOLICITANTE");
        firestore.put("usuarios", email, user);
        return publicUser(email, user);
    }

    @PostMapping("/usuarios/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest request) {
        String email = normalize(request.email());
        Map<String, Object> user;
        try { user = firestore.get("usuarios", email); }
        catch (ResponseStatusException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
            throw e;
        }
        String stored = Objects.toString(user.get("password"), "");
        boolean valid = stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$")
                ? passwordEncoder.matches(request.password(), stored) : stored.equals(request.password());
        if (!valid) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        if (!stored.startsWith("$2")) {
            user.put("password", passwordEncoder.encode(request.password()));
            user.remove("id");
            firestore.put("usuarios", email, user);
        }
        Map<String, Object> result = publicUser(email, user);
        result.put("token", jwtService.issue(email, Objects.toString(user.get("role"), "SOLICITANTE")));
        return result;
    }

    @GetMapping("/usuarios/{email}")
    public Map<String, Object> getUser(@PathVariable String email, Principal principal) {
        if (!normalize(email).equals(normalize(principal.getName()))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes consultar otro usuario");
        Map<String, Object> user = firestore.get("usuarios", normalize(email));
        return publicUser(normalize(email), user);
    }

    @PostMapping("/usuarios/recuperar")
    public Map<String, String> recover(@RequestBody Map<String, String> body) {
        String email = normalize(body.getOrDefault("email", ""));
        return Map.of("message", "Si la cuenta existe, solicita al administrador que restablezca el acceso.");
    }

    @GetMapping("/solicitudes")
    public List<Map<String, Object>> requests(@RequestParam(required = false) String usuarioId, Principal principal) {
        if (hasRole(principal, "INSPECTORIA")) return firestore.list("solicitudes");
        return firestore.listWhere("solicitudes", "usuarioId", normalize(principal.getName()));
    }

    @GetMapping("/solicitudes/{id}")
    public Map<String, Object> request(@PathVariable String id, Principal principal) {
        Map<String, Object> result = firestore.get("solicitudes", id);
        assertOwnerOrInspector(result, principal);
        return result;
    }

    @PostMapping("/solicitudes")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> createRequest(@Valid @RequestBody SolicitudRequest request, Principal principal) {
        Solicitud solicitud = Solicitud.fromRequest(request, normalize(principal.getName()));
        Object bloqueo = spaces().get(solicitud.getEspacio()); // spaces() ya libera los vencidos
        if (bloqueo instanceof List<?> v && v.size() >= 3 && Boolean.FALSE.equals(v.get(0))
                && (solicitud.getFecha() + " a las " + solicitud.getHoraInicio()).compareTo(String.valueOf(v.get(2))) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La sala está en mantenimiento");
        }
        String id = firestore.createSolicitud(solicitud);
        return Map.of("id", id);
    }

    @PatchMapping("/solicitudes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void patchRequest(@PathVariable String id, @RequestBody Map<String, Object> data, Principal principal) {
        Map<String, Object> existing = firestore.get("solicitudes", id);
        assertOwnerOrInspector(existing, principal);
        boolean soloVisto = data.keySet().equals(Set.of("vistoPorSolicitante"));
        if (!hasRole(principal, "INSPECTORIA") && !soloVisto) {
            if (!"Pendiente".equals(existing.get("estado"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes editar solicitudes pendientes");
            Set<String> allowed = Set.of("espacio", "curso", "cantidadAsistentes", "actividad", "fecha", "horaInicio", "horaFin", "editada", "vistoPorSolicitante");
            data.keySet().retainAll(allowed);
        }
        if (data.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No hay cambios válidos");
        firestore.patch("solicitudes", id, data);
    }

    @DeleteMapping("/solicitudes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRequest(@PathVariable String id, Principal principal) {
        Map<String, Object> existing = firestore.get("solicitudes", id);
        assertOwnerOrInspector(existing, principal);
        firestore.delete("solicitudes", id);
    }

    @PostMapping("/solicitudes/limpiar-antiguas")
    @PreAuthorize("hasRole('INSPECTORIA')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cleanupRequests() { firestore.deleteExpiredResolvedRequests(System.currentTimeMillis() - 2L * 24 * 60 * 60 * 1000); }

    @GetMapping("/espacios")
    public Map<String, Object> spaces() {
        try {
            Map<String, Object> stored = firestore.get("configuracion_espacios", "estado");
            Map<String, Object> data = new LinkedHashMap<>(stored);
            data.remove("id");
            boolean changed = false;
            var formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd 'a las' HH:mm", new Locale("es", "ES"));
            var now = java.time.LocalDateTime.now(java.time.ZoneId.of("America/Santiago"));
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                if (entry.getValue() instanceof List<?> values && values.size() >= 3
                        && Boolean.FALSE.equals(values.get(0)) && values.get(2) instanceof String reactivation && !reactivation.isBlank()) {
                    try {
                        if (!java.time.LocalDateTime.parse(reactivation, formatter).isAfter(now)) {
                            entry.setValue(List.of(true, "", ""));
                            changed = true;
                        }
                    } catch (java.time.format.DateTimeParseException ignored) { }
                }
            }
            if (changed) firestore.put("configuracion_espacios", "estado", data);
            data.put("id", "estado");
            return data;
        }
        catch (ResponseStatusException e) { if (e.getStatusCode() == HttpStatus.NOT_FOUND) return Map.of(); throw e; }
    }

    @PutMapping("/espacios")
    @PreAuthorize("hasRole('INSPECTORIA')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateSpaces(@RequestBody Map<String, Object> data) { firestore.put("configuracion_espacios", "estado", data); }

    @GetMapping("/documentos")
    public List<Map<String, Object>> documents() { return firestore.list("documentos_pdf"); }

    @PostMapping("/documentos")
    @PreAuthorize("hasRole('INSPECTORIA')")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> addDocument(@RequestBody Map<String, Object> data) {
        return Map.of("id", firestore.create("documentos_pdf", data));
    }

    @PostMapping(value = "/documentos", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('INSPECTORIA')")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> uploadDocument(@RequestPart("file") MultipartFile file,
                                              @RequestParam String titulo,
                                              @RequestParam(defaultValue = "") String descripcion) throws Exception {
        if (file.isEmpty() || !"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes seleccionar un archivo PDF válido");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "El PDF no puede superar 5 MB");
        }
        byte[] pdfBytes = file.getBytes();
        if (pdfBytes.length < 5 || pdfBytes[0] != '%' || pdfBytes[1] != 'P' || pdfBytes[2] != 'D' || pdfBytes[3] != 'F' || pdfBytes[4] != '-') {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo seleccionado no es un PDF válido");
        }
        if (titulo == null || titulo.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El título es obligatorio");
        // El PDF se guarda en Firestore en trozos (cada documento admite hasta 1 MB)
        String id = UUID.randomUUID().toString();
        String token = UUID.randomUUID().toString();
        int partes = 0;
        for (int inicio = 0; inicio < pdfBytes.length; inicio += TAMANO_PARTE) {
            byte[] trozo = Arrays.copyOfRange(pdfBytes, inicio, Math.min(inicio + TAMANO_PARTE, pdfBytes.length));
            firestore.put("documentos_pdf_partes", id + "_" + partes++,
                    Map.of("datos", com.google.cloud.firestore.Blob.fromBytes(trozo)));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("titulo", titulo.trim());
        data.put("descripcion", descripcion.trim());
        data.put("url", urlPublica + "/api/documentos/archivo/" + id + "?token=" + token);
        data.put("token", token);
        data.put("partes", partes);
        data.put("fechaSubida", Long.toString(System.currentTimeMillis()));
        firestore.put("documentos_pdf", id, data);
        data.put("id", id);
        return data;
    }

    // Sin sesión porque lo abre el navegador: se protege con el token del enlace
    @GetMapping(value = "/documentos/archivo/{id}", produces = "application/pdf")
    public byte[] downloadDocument(@PathVariable String id, @RequestParam String token) throws java.io.IOException {
        Map<String, Object> document = firestore.get("documentos_pdf", id);
        if (!token.equals(document.get("token"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Enlace no válido");
        var salida = new java.io.ByteArrayOutputStream();
        for (int n = 0; n < ((Number) document.get("partes")).intValue(); n++) {
            var parte = firestore.get("documentos_pdf_partes", id + "_" + n);
            salida.write(((com.google.cloud.firestore.Blob) parte.get("datos")).toBytes());
        }
        return salida.toByteArray();
    }

    @DeleteMapping("/documentos/{id}")
    @PreAuthorize("hasRole('INSPECTORIA')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDocument(@PathVariable String id) {
        Map<String, Object> document = firestore.get("documentos_pdf", id);
        String url = Objects.toString(document.get("url"), "");
        if (storageBucket != null && !storageBucket.isBlank() && url.contains("firebasestorage.googleapis.com")) {
            try {
                String encodedObject = url.substring(url.indexOf("/o/") + 3, url.indexOf("?"));
                String objectName = java.net.URLDecoder.decode(encodedObject, StandardCharsets.UTF_8);
                StorageOptions.getDefaultInstance().getService().delete(storageBucket, objectName);
            } catch (RuntimeException ignored) { }
        }
        if (document.get("partes") instanceof Number partes) {
            for (int n = 0; n < partes.intValue(); n++) firestore.delete("documentos_pdf_partes", id + "_" + n);
        }
        firestore.delete("documentos_pdf", id);
    }

    private static String normalize(String value) { return value == null ? "" : value.trim().toLowerCase(Locale.ROOT); }

    private static boolean validRut(String rut) {
        String clean = rut == null ? "" : rut.replace(".", "").replace("-", "").toUpperCase(Locale.ROOT);
        if (clean.length() < 8) return false;
        String body = clean.substring(0, clean.length() - 1);
        char check = clean.charAt(clean.length() - 1);
        int sum = 0;
        int multiplier = 2;
        for (int i = body.length() - 1; i >= 0; i--) {
            if (!Character.isDigit(body.charAt(i))) return false;
            sum += Character.digit(body.charAt(i), 10) * multiplier;
            multiplier = multiplier < 7 ? multiplier + 1 : 2;
        }
        int remainder = 11 - (sum % 11);
        char expected = remainder == 11 ? '0' : remainder == 10 ? 'K' : Character.forDigit(remainder, 10);
        return check == expected;
    }

    private static boolean hasRole(Principal principal, String role) {
        return org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }

    private static void assertOwnerOrInspector(Map<String, Object> request, Principal principal) {
        if (!normalize(Objects.toString(request.get("usuarioId"), "")).equals(normalize(principal.getName()))
                && !hasRole(principal, "INSPECTORIA")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta solicitud");
        }
    }

    private static Map<String, Object> publicUser(String email, Map<String, Object> data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", email);
        result.put("username", data.getOrDefault("username", email));
        result.put("firstName", data.getOrDefault("firstName", ""));
        result.put("lastName", data.getOrDefault("lastName", ""));
        result.put("rut", data.getOrDefault("rut", ""));
        result.put("email", data.getOrDefault("email", email));
        result.put("role", data.getOrDefault("role", "SOLICITANTE"));
        return result;
    }
}
