package cl.escuelamarcelapaz.reservasapi.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DocumentoPdf {
    private String id = "";
    private String titulo = "";
    private String descripcion = "";
    private String url = "";
    private String fechaSubida = "";
}
