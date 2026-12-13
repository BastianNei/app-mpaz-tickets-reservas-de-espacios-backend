package cl.escuelamarcelapaz.reservasapi.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {
    private String id = "";
    private String username = "";
    private String firstName = "";
    private String lastName = "";
    private String rut = "";
    private String email = "";
    @JsonIgnore
    private String password = "";
    private String role = "SOLICITANTE";
}
