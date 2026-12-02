package cl.escuelamarcelapaz.reservasapi.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EstadoEspacio {
    private String nombre = "";
    private boolean disponible = true;
    private String motivo = "";
    private String fechaReactivacion = "";
}
