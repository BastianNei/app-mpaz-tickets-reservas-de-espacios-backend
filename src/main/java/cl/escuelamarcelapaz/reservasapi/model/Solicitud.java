package cl.escuelamarcelapaz.reservasapi.model;

import java.util.LinkedHashMap;
import java.util.Map;

import cl.escuelamarcelapaz.reservasapi.dto.SolicitudRequest;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Solicitud {
    private String id = "";
    private String espacio = "";
    private String fecha = "";
    private String horaInicio = "";
    private String horaFin = "";
    private String actividad = "";
    private String curso = "";
    private Integer cantidadAsistentes = 1;
    private String estado = "Pendiente";
    private String usuarioId = "";
    private String solicitanteNombre = "";
    private String solicitanteApellido = "";
    private String solicitanteRut = "";
    private String solicitanteEmail = "";
    private String motivoRechazo = "";
    private Boolean editada = false;
    private Boolean vistoPorSolicitante = true;
    private Long timestamp = System.currentTimeMillis();

    public static Solicitud fromRequest(SolicitudRequest request, String authenticatedUser) {
        Solicitud solicitud = new Solicitud();
        solicitud.id = request.id() == null ? "" : request.id().trim();
        solicitud.espacio = request.espacio().trim();
        solicitud.fecha = request.fecha();
        solicitud.horaInicio = request.horaInicio();
        solicitud.horaFin = request.horaFin();
        solicitud.actividad = request.actividad().trim();
        solicitud.curso = request.curso().trim();
        solicitud.cantidadAsistentes = request.cantidadAsistentes();
        solicitud.estado = "Pendiente";
        solicitud.usuarioId = authenticatedUser;
        solicitud.solicitanteNombre = emptyIfNull(request.solicitanteNombre());
        solicitud.solicitanteApellido = emptyIfNull(request.solicitanteApellido());
        solicitud.solicitanteRut = emptyIfNull(request.solicitanteRut());
        solicitud.solicitanteEmail = emptyIfNull(request.solicitanteEmail());
        solicitud.motivoRechazo = "";
        solicitud.editada = false;
        solicitud.vistoPorSolicitante = true;
        solicitud.timestamp = System.currentTimeMillis();
        return solicitud;
    }

    public Map<String, Object> toFirestoreMap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("espacio", espacio == null ? "" : espacio);
        data.put("fecha", fecha == null ? "" : fecha);
        data.put("horaInicio", horaInicio == null ? "" : horaInicio);
        data.put("horaFin", horaFin == null ? "" : horaFin);
        data.put("actividad", actividad == null ? "" : actividad);
        data.put("curso", curso == null ? "" : curso);
        data.put("cantidadAsistentes", cantidadAsistentes == null ? 1 : cantidadAsistentes);
        data.put("estado", "Pendiente");
        data.put("usuarioId", usuarioId == null ? "" : usuarioId);
        data.put("solicitanteNombre", solicitanteNombre == null ? "" : solicitanteNombre);
        data.put("solicitanteApellido", solicitanteApellido == null ? "" : solicitanteApellido);
        data.put("solicitanteRut", solicitanteRut == null ? "" : solicitanteRut);
        data.put("solicitanteEmail", solicitanteEmail == null ? "" : solicitanteEmail);
        data.put("motivoRechazo", motivoRechazo == null ? "" : motivoRechazo);
        data.put("editada", false);
        data.put("vistoPorSolicitante", true);
        data.put("timestamp", System.currentTimeMillis());
        return data;
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
