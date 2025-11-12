package alvarez.ef.org;
import java.io.Serializable;
public class Usuario implements Serializable {
    private static final long serialVersionUID = 1L;
    private long id;
    private String nombre;
    private String apellido;
    private String email;
    private String contrasena;
    private int idRol;
    // === vínculo con Firebase ===
    private String firebaseUid;
    private String nombreRol; // Utilizado en DAOs y Adapters para mostrar el rol

    public Usuario() {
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

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public int getIdRol() {
        return idRol;
    }

    public void setIdRol(int idRol) {
        this.idRol = idRol;
    }

    public String getFirebaseUid() { return firebaseUid; }
    public void setFirebaseUid(String firebaseUid) { this.firebaseUid = firebaseUid; }

    // Util en UI
    public String getNombreRol() {
        return idRol == ReservasContract.Rol.ID_ADMIN ? "Administrador" : "Docente";
    }
}