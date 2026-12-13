package cl.escuelamarcelapaz.reservasapi.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SolicitudRequest(
        @Size(max = 180) String id,
        @NotBlank @Size(max = 120) String espacio,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}") String fecha,
        @NotBlank @Pattern(regexp = "(?:[01]\\d|2[0-3]):[0-5]\\d") String horaInicio,
        @NotBlank @Pattern(regexp = "(?:[01]\\d|2[0-3]):[0-5]\\d") String horaFin,
        @NotBlank @Size(max = 500) String actividad,
        @NotBlank @Size(max = 100) String curso,
        @NotNull @Min(1) @Max(500) Integer cantidadAsistentes,
        String solicitanteNombre,
        String solicitanteApellido,
        String solicitanteRut,
        String solicitanteEmail
) {}
