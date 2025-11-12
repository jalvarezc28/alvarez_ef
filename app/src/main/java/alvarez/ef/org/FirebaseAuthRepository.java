package alvarez.ef.org;

import android.app.Activity;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * Login con FirebaseAuth y réplica segura en SQLite (hash + salt).
 * Creación de usuarios desde Admin usando un AUTH SECUNDARIO para
 * no cerrar la sesión del admin y para que Firestore escriba con el UID creado.
 */
public class FirebaseAuthRepository {

    private static final String TAG = "FirebaseAuthRepo";
    private static final String SECONDARY_NAME = "ADMIN_HELPER";

    private final Activity activity;
    private final FirebaseAuth auth;              // auth principal (admin o quien inicie sesión)
    private final FirebaseFirestore firestore;    // firestore ligado al app principal
    private final UsuarioDAO usuarioDAO;

    // === MEJORA: guardamos referencia al app secundario para vincular Firestore correctamente ===
    private FirebaseApp secondaryApp;

    public FirebaseAuthRepository(Activity activity, ReservasDbHelper dbHelper) {
        this.activity = activity;
        // Asegura inicialización (idempotente)
        try { FirebaseApp.initializeApp(activity); } catch (IllegalStateException ignored) {}
        this.auth = FirebaseAuth.getInstance();
        this.firestore = FirebaseFirestore.getInstance();
        this.usuarioDAO = new UsuarioDAO(dbHelper);
    }

    // -------------------- LOGIN --------------------
    public interface SignInCallback {
        void onSuccess(Usuario userLocal, FirebaseUser userFb);
        void onError(String message);
    }

    public void signIn(String email, String password, SignInCallback cb) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser fbUser = result.getUser();
                    if (fbUser == null) { cb.onError("Firebase no devolvió usuario."); return; }

                    // Traer perfil (colección 'users') por email; si no existe, usamos defaults
                    firestore.collection("users")
                            .whereEqualTo("email", email)
                            .limit(1)
                            .get()
                            .addOnSuccessListener(qs -> {
                                int rolId = ReservasContract.Rol.ID_DOCENTE;
                                String nombre = "", apellido = "";
                                String uid = fbUser.getUid();

                                if (!qs.isEmpty()) {
                                    DocumentSnapshot d = qs.getDocuments().get(0);
                                    Long r = d.getLong("rolId");
                                    if (r != null) rolId = r.intValue();
                                    nombre   = d.getString("nombre")   != null ? d.getString("nombre")   : "";
                                    apellido = d.getString("apellido") != null ? d.getString("apellido") : "";
                                }

                                // Replica/actualiza en SQLite con hash+salt
                                Usuario u = usuarioDAO.getByEmail(email);
                                String salt = SecurityUtil.generateSalt();
                                String hash = SecurityUtil.hashPassword(password, salt);

                                if (u == null) {
                                    u = new Usuario();
                                    u.setNombre(nombre);
                                    u.setApellido(apellido);
                                    u.setEmail(email);
                                    u.setIdRol(rolId);
                                    u.setFirebaseUid(uid);
                                    usuarioDAO.insertarUsuarioSeguro(u, hash, salt);
                                } else {
                                    u.setNombre(nombre);
                                    u.setApellido(apellido);
                                    u.setIdRol(rolId);
                                    u.setFirebaseUid(uid);
                                    usuarioDAO.actualizarHashSiCambia(u.getId(), hash, salt);
                                    usuarioDAO.actualizarPerfil(u);
                                }
                                cb.onSuccess(u, fbUser);
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Firestore users query fail", e);
                                cb.onError(mensajeFirestore(e));
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Firebase signIn fail", e);
                    cb.onError(mensajeAuth(e));
                });
    }

    // -------------------- CREACIÓN DESDE ADMIN --------------------
    // Prepara un AUTH secundario y conserva su FirebaseApp
    private FirebaseAuth getSecondaryAuth() {
        try {
            secondaryApp = FirebaseApp.getInstance(SECONDARY_NAME);
            return FirebaseAuth.getInstance(secondaryApp);
        } catch (IllegalStateException notFound) {
            FirebaseOptions opts = FirebaseApp.getInstance().getOptions();
            secondaryApp = FirebaseApp.initializeApp(activity, opts, SECONDARY_NAME);
            return FirebaseAuth.getInstance(secondaryApp);
        }
    }

    public interface CreateCallback {
        void onSuccess(String uid);
        void onError(String message);
    }

    public void createUserAsAdmin(String email, String password, String nombre, String apellido, int rolId, CreateCallback cb) {
        FirebaseAuth secondaryAuth = getSecondaryAuth();

        secondaryAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(res -> {
                    FirebaseUser created = res.getUser();
                    if (created == null) { cb.onError("No se obtuvo UID creado."); return; }
                    String uid = created.getUid();

                    // === MEJORA CLAVE: usar Firestore LIGADO AL APP SECUNDARIO (usuario recién creado)
                    FirebaseFirestore fsSecondary = FirebaseFirestore.getInstance(secondaryApp);

                    Map<String, Object> doc = new HashMap<>();
                    doc.put("email", email);
                    doc.put("nombre", nombre);
                    doc.put("apellido", apellido);
                    doc.put("rolId", rolId);
                    doc.put("uid", uid);

                    fsSecondary.collection("users").document(uid)
                            .set(doc)
                            .addOnSuccessListener(unused -> {
                                // Réplica local segura (hash + salt)
                                String salt = SecurityUtil.generateSalt();
                                String hash = SecurityUtil.hashPassword(password, salt);
                                Usuario u = new Usuario();
                                u.setNombre(nombre);
                                u.setApellido(apellido);
                                u.setEmail(email);
                                u.setIdRol(rolId);
                                u.setFirebaseUid(uid);
                                usuarioDAO.insertarUsuarioSeguro(u, hash, salt);

                                // Cerrar sesión del AUTH secundario para no afectar al admin
                                secondaryAuth.signOut();
                                cb.onSuccess(uid);
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Firestore (secondary) set fail", e);
                                secondaryAuth.signOut();
                                cb.onError(mensajeFirestore(e));
                            });

                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "createUserWithEmailAndPassword fail", e);
                    cb.onError(mensajeAuth(e));
                });
    }

    // -------------------- Helpers de mensajes bonitos --------------------
    private String mensajeAuth(Exception e) {
        if (e instanceof FirebaseAuthException) {
            String code = ((FirebaseAuthException) e).getErrorCode();
            switch (code) {
                case "ERROR_OPERATION_NOT_ALLOWED":
                    return "Proveedor Email/Password deshabilitado en Firebase → Habilítalo en Authentication > Método de acceso.";
                case "ERROR_EMAIL_ALREADY_IN_USE":
                    return "Ese correo ya está registrado en Firebase.";
                case "ERROR_INVALID_EMAIL":
                    return "Correo inválido para Firebase.";
                case "ERROR_WEAK_PASSWORD":
                    return "Contraseña débil (mínimo 6 caracteres).";
                default:
                    return "Auth error (" + code + "): " + e.getMessage();
            }
        }
        return "Auth error: " + e.getMessage();
    }

    private String mensajeFirestore(Exception e) {
        String m = e.getMessage() != null ? e.getMessage() : "Error Firestore.";
        if (m.contains("PERMISSION_DENIED")) {
            return "Permiso denegado en Firestore. Revisa reglas o usa el app secundario (ya aplicado).";
        }
        if (m.contains("NOT_FOUND") && m.contains("default database")) {
            return "Tu proyecto aún no tiene Firestore inicializado. Crea la base en Firebase > Firestore Database.";
        }
        return "Firestore: " + m;
    }
}
