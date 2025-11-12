package alvarez.ef.org;

public class Ambiente {
    private long id;
    private String nombre; // Ej: A301 (guardado en mayúsculas)
    private long idTipoAmbiente;
    private String nombreTipoAmbiente; // Ej: Laboratorio (para listados)
    private String estado; // Ej: DISPONIBLE, RESERVADO, SUSPENDIDO

    public Ambiente() {
    }
    public Ambiente(long id, String nombre, String tipoNombre, String estado) {
        this.id = id;
        this.nombre = nombre;
        this.nombreTipoAmbiente = tipoNombre;
        this.estado = estado;
        // La propiedad idTipo puede dejarse sin asignar si no es crítica para el placeholder
    }

    // Getters y Setters
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public long getIdTipoAmbiente() {
        return idTipoAmbiente;
    }

    public void setIdTipoAmbiente(long idTipoAmbiente) {
        this.idTipoAmbiente = idTipoAmbiente;
    }

    public String getNombreTipoAmbiente() {
        return nombreTipoAmbiente;
    }

    public void setNombreTipoAmbiente(String nombreTipoAmbiente) {
        this.nombreTipoAmbiente = nombreTipoAmbiente;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    // Usado en Spinners/Listas para mostrar ID + Tipo + Nombre (Ej: 1 - Laboratorio A301)

    @Override
    public String toString() {
        // Esto es lo que se mostrará en el Spinner: "TipoAmbiente NombreAmbiente"
        return nombreTipoAmbiente + " " + nombre;
    }
}