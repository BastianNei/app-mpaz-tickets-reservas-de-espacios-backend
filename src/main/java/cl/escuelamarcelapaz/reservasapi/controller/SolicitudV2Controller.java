package cl.escuelamarcelapaz.reservasapi.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import java.security.Principal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import cl.escuelamarcelapaz.reservasapi.assembler.SolicitudModelAssembler;
import cl.escuelamarcelapaz.reservasapi.dto.SolicitudDto;
import cl.escuelamarcelapaz.reservasapi.service.FirestoreService;

@RestController("solicitudControllerV2")
@RequestMapping("/api/v2/solicitudes")
public class SolicitudV2Controller {
    private final FirestoreService firestore;
    private final SolicitudModelAssembler assembler;

    public SolicitudV2Controller(FirestoreService firestore, SolicitudModelAssembler assembler) {
        this.firestore = firestore;
        this.assembler = assembler;
    }

    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public CollectionModel<EntityModel<SolicitudDto>> all(Principal principal) {
        List<Map<String, Object>> rows = isInspector()
                ? firestore.list("solicitudes")
                : firestore.listWhere("solicitudes", "usuarioId", normalize(principal.getName()));
        List<EntityModel<SolicitudDto>> items = rows.stream()
                .map(SolicitudDto::fromFirestore)
                .map(assembler::toModel)
                .toList();
        return CollectionModel.of(items,
                linkTo(methodOn(SolicitudV2Controller.class).all(null)).withSelfRel());
    }

    @GetMapping(value = "/{id}", produces = MediaTypes.HAL_JSON_VALUE)
    public EntityModel<SolicitudDto> byId(@PathVariable String id, Principal principal) {
        Map<String, Object> row = firestore.get("solicitudes", id);
        if (!normalize(Objects.toString(row.get("usuarioId"), "")).equals(normalize(principal.getName()))
                && !isInspector()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta solicitud");
        }
        return assembler.toModel(SolicitudDto.fromFirestore(row));
    }

    private static boolean isInspector() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_INSPECTORIA"));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
