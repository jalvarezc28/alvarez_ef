package alvarez.ef.org;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * === ADAPTACIÓN: Login con Firebase Auth + ruteo por ROL (Firestore) ===
 * - Muestra Toasts en cada estado (validación, éxito, error).
 * - Si el login es correcto, lee users/{uid}.rolId y navega:
 *     rolId == 1 -> AdminPanelActivity
 *     rolId == 2 -> DocentePanelActivity (por defecto)
 * - (Opcional) Replica al SQLite con hash+salt si están disponibles UsuarioDAO/SecurityUtil.
 */
public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore firestore;

    private EditText emailField, passwordField;
    private Button loginButton;

    // (Opcional) réplica local segura
    private ReservasDbHelper dbHelper;
    private UsuarioDAO usuarioDAO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Si tu layout se llama "activity_login", usa ese:
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        // (Opcional) init SQLite helpers si los tienes en el proyecto:
        dbHelper = ReservasDbHelper.getInstance(this);
        usuarioDAO = new UsuarioDAO(dbHelper);

        // Ajusta los IDs a los de tu layout:
        emailField = findViewById(R.id.edit_text_email);     // o R.id.email si usas el del ejercicio
        passwordField = findViewById(R.id.edit_text_password); // o R.id.password
        loginButton = findViewById(R.id.button_login);       // o R.id.login

        loginButton.setOnClickListener(this::onLoginClicked);
    }

    private void onLoginClicked(View v) {
        String email = emailField.getText() != null ? emailField.getText().toString().trim() : "";
        String password = passwordField.getText() != null ? passwordField.getText().toString() : "";

        // === Validaciones rápidas ===
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Correo inválido.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres.", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Validando credenciales...", Toast.LENGTH_SHORT).show();

        // === Login Firebase Auth (igual que tu ejemplo) ===
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(this::onLoginSuccess)
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Inicio de sesión fallido. Verifica tus credenciales.", Toast.LENGTH_LONG).show();
                });
    }

    private void onLoginSuccess(AuthResult result) {
        FirebaseUser user = result.getUser();
        if (user == null) {
            Toast.makeText(this, "Error inesperado: sin usuario Firebase.", Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "¡Inicio de sesión exitoso!", Toast.LENGTH_SHORT).show();

        // Obtener rol desde Firestore: users/{uid}
        String uid = user.getUid();
        firestore.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> handleRoleAndRoute(doc, user))
                .addOnFailureListener(e -> {
                    // Sin doc/lectura falló → asumir docente
                    Toast.makeText(this, "No se pudo leer el rol (Firestore). Continuando como DOCENTE.", Toast.LENGTH_LONG).show();
                    // Aún si falla, creamos un objeto parcial para pasarlo correctamente.
                    Usuario usuarioFallido = new Usuario();
                    usuarioFallido.setEmail(user.getEmail());
                    usuarioFallido.setFirebaseUid(user.getUid());
                    usuarioFallido.setIdRol(ReservasContract.Rol.ID_DOCENTE);
                    routeAfterLogin(usuarioFallido);
                });
    }

    private void handleRoleAndRoute(DocumentSnapshot doc, FirebaseUser fbUser) {
        // Crear un objeto Usuario para almacenar toda la información.
        Usuario usuarioCompleto = new Usuario();
        usuarioCompleto.setEmail(fbUser.getEmail());
        usuarioCompleto.setFirebaseUid(fbUser.getUid());
        usuarioCompleto.setIdRol(ReservasContract.Rol.ID_DOCENTE); // Rol por defecto si algo falla

        if (doc != null && doc.exists()) {
            // Si el documento existe, llenamos los datos desde Firestore.
            Long r = doc.getLong("rolId");
            if (r != null) {
                usuarioCompleto.setIdRol(r.intValue());
            }
            usuarioCompleto.setNombre(doc.getString("nombre") != null ? doc.getString("nombre") : "");
            usuarioCompleto.setApellido(doc.getString("apellido") != null ? doc.getString("apellido") : "");
            Toast.makeText(this, "Rol detectado: " + usuarioCompleto.getNombreRol(), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Perfil no encontrado en Firestore. Usando rol DOCENTE.", Toast.LENGTH_LONG).show();
        }

        // Replicar en la base de datos local para tener consistencia y obtener el ID de SQLite.
        try {
            String plainPassword = passwordField.getText().toString();
            replicateLocalSecure(
                    usuarioCompleto.getEmail(),
                    plainPassword,
                    usuarioCompleto.getIdRol(),
                    usuarioCompleto.getFirebaseUid(),
                    usuarioCompleto.getNombre(),
                    usuarioCompleto.getApellido()
            );
            // Volvemos a consultar el DAO para obtener el usuario con su ID autoincremental de SQLite.
            Usuario usuarioLocal = usuarioDAO.getByEmail(fbUser.getEmail());
            if (usuarioLocal != null) {
                usuarioCompleto.setId(usuarioLocal.getId());
            }
        } catch (Exception ignored) {}

        // Llamamos a la nueva versión de routeAfterLogin.
        routeAfterLogin(usuarioCompleto);
    }

    // === CORRECCIÓN 2: Modificar routeAfterLogin para que envíe el objeto completo ===
    private void routeAfterLogin(Usuario usuario) {
        // Decide a qué actividad ir basado en el rol del objeto.
        Intent intent = (usuario.getIdRol() == ReservasContract.Rol.ID_ADMIN)
                ? new Intent(this, AdminPanelActivity.class)
                : new Intent(this, DocentePanelActivity.class);

        // Pasa el objeto Usuario COMPLETO y serializado a la siguiente actividad.
        // Esto es lo que AdminPanelActivity y DocentePanelActivity esperan.
        intent.putExtra("USUARIO_LOGEADO", usuario);

        try {
            startActivity(intent);
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo abrir la pantalla: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
        }
    }

    // === (Opcional) réplica local con hash + salt (solo si tienes estas clases) ===
    private void replicateLocalSecure(String email, String plainPassword, int rolId, String uid, String nombre, String apellido) {
        if (usuarioDAO == null) return;
        Usuario u = usuarioDAO.getByEmail(email);
        String salt = SecurityUtil.generateSalt();
        String hash = SecurityUtil.hashPassword(plainPassword, salt);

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
    }
}
