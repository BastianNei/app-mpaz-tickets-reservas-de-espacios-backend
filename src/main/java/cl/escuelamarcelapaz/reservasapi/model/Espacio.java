package cl.escuelamarcelapaz.reservasapi.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Espacio {
    private String id = "";
    private String nombre = "";
    private String descripcion = "";
    private String ubicacion = "";
    private Integer capacidad = 0;
    private boolean disponible = true;
    private String motivoBloqueo = "";
    private String fechaReactivacion = "";
}
