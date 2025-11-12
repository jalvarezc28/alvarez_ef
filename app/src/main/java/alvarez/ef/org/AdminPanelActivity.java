package alvarez.ef.org;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AdminPanelActivity extends AppCompatActivity {

    private Usuario usuarioLogeado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_panel);

        // Recuperar datos del usuario
        usuarioLogeado = (Usuario) getIntent().getSerializableExtra("USUARIO_LOGEADO");
        if (usuarioLogeado == null) {
            Toast.makeText(this, "Error de sesión. Volviendo a Login.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        TextView welcomeText = findViewById(R.id.text_view_admin_welcome);
        welcomeText.setText("Bienvenido, " + usuarioLogeado.getNombre() + " - Panel de Administración");

        // Configuración de botones de navegación (cumpliendo la consigna)

        // 1. Gestión de Usuarios
        findViewById(R.id.btn_gestion_usuarios).setOnClickListener(v ->
                startActivity(new Intent(this, GestionUsuariosActivity.class))
        );

        // 2. Gestión de Ambientes
        findViewById(R.id.btn_gestion_ambientes).setOnClickListener(v ->
                startActivity(new Intent(this, GestionAmbientesActivity.class))
        );

        // 3. Gestión de Reservas (CRUD)
        findViewById(R.id.btn_gestion_reservas).setOnClickListener(v ->
                // Pasa el ID del usuario y rol para la lógica de creación (Admin/Docente)
                startActivity(new Intent(this, GestionReservasActivity.class)
                        .putExtra("USUARIO_ID", usuarioLogeado.getId())
                        .putExtra("USUARIO_ROL", usuarioLogeado.getIdRol()))
        );

        // 4. Ver/Aprobar Reservas
        findViewById(R.id.btn_ver_reservas).setOnClickListener(v ->
                startActivity(new Intent(this, VerReservasActivity.class)
                        .putExtra("USUARIO_ROL", usuarioLogeado.getIdRol())) // Se usa el rol para habilitar el botón Aprobar
        );

        // Cerrar Sesión
        findViewById(R.id.btn_cerrar_sesion).setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }
}