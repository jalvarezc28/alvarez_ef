package alvarez.ef.org;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView; // <-- CAMBIO IMPORTANTE
import android.widget.EditText;
// import android.widget.Spinner; // Se elimina el import del Spinner
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;

import java.util.Arrays;
import java.util.List;

public class GestionUsuariosActivity extends AppCompatActivity {

    private EditText etId, etNombre, etApellido, etEmail, etContrasena;
    // --- CAMBIO: Usar AutoCompleteTextView en lugar de Spinner ---
    private AutoCompleteTextView spRol;
    private UsuarioDAO usuarioDAO;
    private FirebaseAuthRepository authRepo;
    private UsuarioAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gestion_usuarios);

        usuarioDAO = new UsuarioDAO(ReservasDbHelper.getInstance(this));
        authRepo = new FirebaseAuthRepository(this, ReservasDbHelper.getInstance(this));

        // Vistas
        etId = findViewById(R.id.et_usuario_id);
        etNombre = findViewById(R.id.et_usuario_nombre);
        etApellido = findViewById(R.id.et_usuario_apellido);
        etEmail = findViewById(R.id.et_usuario_email);
        etContrasena = findViewById(R.id.et_usuario_contrasena);
        spRol = findViewById(R.id.spinner_usuario_rol); // Ahora se asigna a un AutoCompleteTextView

        // --- CAMBIO: Configuración del ArrayAdapter para AutoCompleteTextView ---
        List<String> roles = Arrays.asList("Administrador", "Docente");
        ArrayAdapter<String> rolAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, roles);
        spRol.setAdapter(rolAdapter);
        spRol.setText(roles.get(1), false); // Seleccionar "Docente" por defecto

        // Recycler
        RecyclerView rv = findViewById(R.id.recycler_view_usuarios);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UsuarioAdapter(this);
        rv.setAdapter(adapter);

        adapter.setOnItemClickListener(usuario -> {
            // Cargar datos al formulario
            etId.setText(String.valueOf(usuario.getId()));
            etNombre.setText(usuario.getNombre());
            etApellido.setText(usuario.getApellido());
            etEmail.setText(usuario.getEmail());
            etContrasena.setText(""); // nunca precargar password
            // --- CAMBIO: Usar setText para seleccionar el rol ---
            String rolNombre = (usuario.getIdRol() == ReservasContract.Rol.ID_ADMIN) ? "Administrador" : "Docente";
            spRol.setText(rolNombre, false);
        });

        // Botones
        MaterialButton btnLimpiar = findViewById(R.id.btn_limpiar_usuario);
        MaterialButton btnGrabar = findViewById(R.id.btn_grabar_usuario);
        MaterialButton btnBorrar = findViewById(R.id.btn_borrar_usuario);

        btnLimpiar.setOnClickListener(v -> limpiarCampos());
        btnGrabar.setOnClickListener(this::grabarUsuarioComoAdmin);
        btnBorrar.setOnClickListener(this::borrarUsuarioLocal);

        cargarUsuarios();
    }

    private void cargarUsuarios() {
        List<Usuario> lista = usuarioDAO.listarUsuarios();
        adapter.setDatos(lista);
    }

    private void grabarUsuarioComoAdmin(View v) {
        String nombre = etNombre.getText().toString().trim();
        String apellido = etApellido.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String pass = etContrasena.getText().toString();

        // --- CAMBIO: Obtener el rol desde el texto del AutoCompleteTextView ---
        String rolSeleccionado = spRol.getText().toString();
        int rolId = rolSeleccionado.equals("Administrador") ? ReservasContract.Rol.ID_ADMIN : ReservasContract.Rol.ID_DOCENTE;

        if (nombre.isEmpty() || apellido.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches() || pass.length() < 6) {
            Toast.makeText(this, "Verifique los campos. Contraseña mínima de 6 caracteres.", Toast.LENGTH_SHORT).show();
            return;
        }

        authRepo.createUserAsAdmin(email, pass, nombre, apellido, rolId, new FirebaseAuthRepository.CreateCallback() {
            @Override public void onSuccess(String uid) {
                Toast.makeText(GestionUsuariosActivity.this, "Usuario creado (uid: " + uid + ")", Toast.LENGTH_LONG).show();
                limpiarCampos();
                cargarUsuarios();
            }
            @Override public void onError(String message) {
                Toast.makeText(GestionUsuariosActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void borrarUsuarioLocal(View v) {
        String id = etId.getText().toString();
        if (id.isEmpty()) {
            Toast.makeText(this, "Seleccione un usuario de la lista.", Toast.LENGTH_SHORT).show();
            return;
        }
        long userId = Long.parseLong(id);
        new AlertDialog.Builder(this)
                .setTitle("Borrar usuario")
                .setMessage("¿Eliminar localmente el usuario ID " + userId + "?")
                .setPositiveButton("Sí", (d, w) -> {
                    int rows = usuarioDAO.borrarPorId(userId);
                    if (rows > 0) {
                        Toast.makeText(this, "Eliminado localmente.", Toast.LENGTH_SHORT).show();
                        limpiarCampos();
                        cargarUsuarios();
                    } else {
                        Toast.makeText(this, "No se pudo eliminar.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void limpiarCampos() {
        etId.setText("");
        etNombre.setText("");
        etApellido.setText("");
        etEmail.setText("");
        etContrasena.setText("");
        // --- CAMBIO: Limpiar el AutoCompleteTextView ---
        if (spRol.getAdapter() != null && spRol.getAdapter().getCount() > 1) {
            spRol.setText(((ArrayAdapter<String>)spRol.getAdapter()).getItem(1), false); // Reset a "Docente"
        }
        spRol.clearFocus();
    }
}