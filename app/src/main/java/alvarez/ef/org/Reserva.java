package alvarez.ef.org;

public class Reserva {
    private long id;
    private long idAmbiente;
    private long idUsuario;
    private String nombreAmbiente; // Para listados: Ej: Laboratorio A301
    private String nombreUsuario; // Para listados: Ej: Jonathan Alvarez
    private String fechaInicio; // Formato DATETIME (YYYY-MM-DD HH:MM:SS)
    private String fechaFin;    // Formato DATETIME
    private String motivo;
    private String estadoReserva; // Ej: PENDIENTE, APROBADA, RECHAZADA

    // --- NUEVOS CAMPOS PARA GEOLOCALIZACIÓN ---
    private double lat;
    private double lng;


    public Reserva() {
    }

    // Getters y Setters
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getIdAmbiente() {
        return idAmbiente;
    }

    public void setIdAmbiente(long idAmbiente) {
        this.idAmbiente = idAmbiente;
    }

    public long getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(long idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getNombreAmbiente() {
        return nombreAmbiente;
    }

    public void setNombreAmbiente(String nombreAmbiente) {
        this.nombreAmbiente = nombreAmbiente;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(String fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public String getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(String fechaFin) {
        this.fechaFin = fechaFin;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getEstadoReserva() {
        return estadoReserva;
    }

    public void setEstadoReserva(String estadoReserva) {
        this.estadoReserva = estadoReserva;
    }

    // --- NUEVOS GETTERS Y SETTERS ---
    public double getLat() {
        return lat;
    }

    public void setLat(double lat) {
        this.lat = lat;
    }

    public double getLng() {
        return lng;
    }

    public void setLng(double lng) {
        this.lng = lng;
    }

}