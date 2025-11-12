package alvarez.ef.org;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView; // <-- CAMBIO IMPORTANTE
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class VerReservasActivity extends AppCompatActivity {

    private ReservaDAO reservaDAO;
    private AutoCompleteTextView spFiltroEstado; // <-- CAMBIO IMPORTANTE
    private ReservaAdapter adapter; // <-- AHORA SÍ SE USA
    private RecyclerView recyclerView;

    private int usuarioRol;
    private Long usuarioId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ver_reservas);

        usuarioRol = getIntent().getIntExtra("USUARIO_ROL", -1);
        // Aseguramos que si el ID no se pasa, se trate como nulo
        long idFromIntent = getIntent().getLongExtra("USUARIO_ID", -1);
        usuarioId = (idFromIntent != -1) ? idFromIntent : null;

        reservaDAO = new ReservaDAO(ReservasDbHelper.getInstance(this));

        spFiltroEstado = findViewById(R.id.spinner_filtro_estado);
        Button btnFiltrar = findViewById(R.id.btn_filtrar_reservas);
        recyclerView = findViewById(R.id.recycler_view_reservas_aprobacion);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // --- LÓGICA ACTIVADA ---
        // Inicializamos el adapter con una lista vacía.
        adapter = new ReservaAdapter(this, new ArrayList<>());
        recyclerView.setAdapter(adapter);
        // --- FIN LÓGICA ACTIVADA ---

        // Configurar el dropdown de filtro
        String[] estadosArray = getResources().getStringArray(R.array.estados_reserva_array);
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, estadosArray);
        spFiltroEstado.setAdapter(spinnerAdapter);
        if (estadosArray.length > 0) {
            spFiltroEstado.setText(estadosArray[0], false); // Seleccionar "TODOS" por defecto
        }

        btnFiltrar.setOnClickListener(v -> listarReservasFiltradas());

        // Lógica para que el Admin pueda aprobar reservas PENDIENTES
        if (usuarioRol == ReservasContract.Rol.ID_ADMIN) {
            adapter.setOnItemClickListener(new ReservaAdapter.OnItemClickListener() {
                @Override
                public void onItemClick(Reserva reserva) {
                    if (reserva.getEstadoReserva().equals(ReservasContract.ESTADO_RESERVA_PENDIENTE)) {
                        confirmarAprobacion(reserva);
                    } else {
                        Toast.makeText(VerReservasActivity.this, "Solo se pueden aprobar reservas PENDIENTES.", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onDeleteClick(Reserva reserva) {
                    // No implementado aquí
                }
            });
        }

        listarReservasFiltradas(); // Carga inicial de datos
    }

    private void listarReservasFiltradas() {
        String estadoSeleccionado = spFiltroEstado.getText().toString();

        // El DAO ya maneja el caso de "TODOS", no necesitamos convertirlo a null.
        List<Reserva> lista = reservaDAO.listarReservas(estadoSeleccionado, usuarioId);

        if (adapter != null) {
            adapter.setDatos(lista); // Actualiza el RecyclerView con los nuevos datos
        }

        if (lista.isEmpty()) {
            Toast.makeText(this, "No se encontraron reservas con ese filtro.", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmarAprobacion(Reserva reserva) {
        new AlertDialog.Builder(this)
                .setTitle("Aprobar Reserva")
                .setMessage("¿Desea aprobar la reserva ID: " + reserva.getId() + " para el ambiente '" + reserva.getNombreAmbiente() + "'?")
                .setPositiveButton("Sí, Aprobar", (dialog, which) -> aprobarReserva(reserva))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void aprobarReserva(Reserva reserva) {
        if (usuarioRol != ReservasContract.Rol.ID_ADMIN) {
            Toast.makeText(this, "Acción no permitida.", Toast.LENGTH_SHORT).show();
            return;
        }

        // El DAO se encarga de cambiar el estado de la reserva y del ambiente
        int filas = reservaDAO.actualizarEstado(reserva.getId(), ReservasContract.ESTADO_RESERVA_APROBADA);

        if (filas > 0) {
            Toast.makeText(this, "Reserva APROBADA.", Toast.LENGTH_LONG).show();
            listarReservasFiltradas(); // Recargar la lista para que se actualice el estado
        } else {
            Toast.makeText(this, "Error al aprobar la reserva. Es posible que se solape con otra ya aprobada.", Toast.LENGTH_LONG).show();
        }
    }
}