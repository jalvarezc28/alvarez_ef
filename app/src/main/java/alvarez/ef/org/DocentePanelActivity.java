package alvarez.ef.org;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class DocentePanelActivity extends AppCompatActivity {

    private Usuario usuarioLogeado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_docente_panel);

        // Recuperar datos del usuario
        usuarioLogeado = (Usuario) getIntent().getSerializableExtra("USUARIO_LOGEADO");
        if (usuarioLogeado == null) {
            Toast.makeText(this, "Error de sesión. Volviendo a Login.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        TextView welcomeText = findViewById(R.id.text_view_docente_welcome);
        welcomeText.setText("Bienvenido, " + usuarioLogeado.getNombre() + " - Mis Reservas");

        // 1. Gestión de Mis Reservas (CRUD)
        findViewById(R.id.btn_mis_reservas).setOnClickListener(v ->
                // El Docente solo gestiona sus propias reservas
                startActivity(new Intent(this, GestionReservasActivity.class)
                        .putExtra("USUARIO_ID", usuarioLogeado.getId())
                        .putExtra("USUARIO_ROL", usuarioLogeado.getIdRol()))
        );

        // 2. Ver Estado de Reservas
        findViewById(R.id.btn_docente_ver_reservas).setOnClickListener(v ->
                startActivity(new Intent(this, VerReservasActivity.class)
                        .putExtra("USUARIO_ROL", usuarioLogeado.getIdRol()) // Se usa para filtrar por estado si es necesario
                        .putExtra("USUARIO_ID", usuarioLogeado.getId())) // Pasa el ID para que liste SOLO las suyas
        );

        // Cerrar Sesión
        findViewById(R.id.btn_docente_cerrar_sesion).setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }
}