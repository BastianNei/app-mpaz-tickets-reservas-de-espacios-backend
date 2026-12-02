package cl.escuelamarcelapaz.reservasapi.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroUsuarioRequest(
        @NotBlank @Size(min = 3, max = 80) String firstName,
        @NotBlank @Size(min = 3, max = 100) String lastName,
        @NotBlank String rut,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 100) String password
) {}
