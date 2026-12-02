package cl.escuelamarcelapaz.reservasapi.dto;

import java.util.Map;
import java.util.Objects;

public record SolicitudDto(
        String id,
        String espacio,
        String fecha,
        String horaInicio,
        String horaFin,
        String actividad,
        String curso,
        int cantidadAsistentes,
        String estado,
        String usuarioId,
        String solicitanteNombre,
        String solicitanteApellido,
        String solicitanteRut,
        String solicitanteEmail,
        String motivoRechazo,
        boolean editada,
        boolean vistoPorSolicitante,
        long timestamp
) {
    public static SolicitudDto fromFirestore(Map<String, Object> data) {
        return new SolicitudDto(
                text(data, "id"),
                text(data, "espacio"),
                text(data, "fecha"),
                text(data, "horaInicio"),
                text(data, "horaFin"),
                text(data, "actividad"),
                text(data, "curso"),
                number(data.get("cantidadAsistentes"), 1).intValue(),
                text(data, "estado"),
                text(data, "usuarioId"),
                text(data, "solicitanteNombre"),
                text(data, "solicitanteApellido"),
                text(data, "solicitanteRut"),
                text(data, "solicitanteEmail"),
                text(data, "motivoRechazo"),
                Boolean.TRUE.equals(data.get("editada")),
                !Boolean.FALSE.equals(data.get("vistoPorSolicitante")),
                number(data.get("timestamp"), 0L).longValue()
        );
    }

    private static String text(Map<String, Object> data, String field) {
        return Objects.toString(data.get(field), "");
    }

    private static Number number(Object value, Number fallback) {
        if (value instanceof Number number) return number;
        try {
            return Long.parseLong(Objects.toString(value, ""));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
