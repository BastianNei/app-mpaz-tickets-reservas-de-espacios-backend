package cl.escuelamarcelapaz.reservasapi.assembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import cl.escuelamarcelapaz.reservasapi.controller.SolicitudV2Controller;
import cl.escuelamarcelapaz.reservasapi.dto.SolicitudDto;

@Component
public class SolicitudModelAssembler implements RepresentationModelAssembler<SolicitudDto, EntityModel<SolicitudDto>> {
    @Override
    public EntityModel<SolicitudDto> toModel(SolicitudDto solicitud) {
        return EntityModel.of(solicitud,
                linkTo(methodOn(SolicitudV2Controller.class).byId(solicitud.id(), null)).withSelfRel(),
                linkTo(methodOn(SolicitudV2Controller.class).all(null)).withRel("solicitudes"));
    }
}
