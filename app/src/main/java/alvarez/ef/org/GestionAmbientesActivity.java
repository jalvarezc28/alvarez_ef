package alvarez.ef.org;

import android.os.Bundle;
import android.text.InputFilter;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button; // Puedes usar Button o MaterialButton
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class GestionAmbientesActivity extends AppCompatActivity {

    private EditText etId, etNombre;
    private AutoCompleteTextView spTipoAmbiente, spEstadoAmbiente;
    private AmbienteDAO ambienteDAO;
    private TipoAmbienteDAO tipoAmbienteDAO;
    private List<TipoAmbiente> tiposAmbiente;

    private RecyclerView recyclerView;
    private AmbienteAdapter adapter;
    private List<Ambiente> ambientesList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gestion_ambientes);

        ReservasDbHelper dbHelper = ReservasDbHelper.getInstance(this);
        ambienteDAO = new AmbienteDAO(dbHelper);
        tipoAmbienteDAO = new TipoAmbienteDAO(dbHelper);

        etId = findViewById(R.id.et_ambiente_id);
        etNombre = findViewById(R.id.et_ambiente_nombre);
        spTipoAmbiente = findViewById(R.id.spinner_tipo_ambiente);
        spEstadoAmbiente = findViewById(R.id.spinner_estado_ambiente);

        // --- AHORA BUSCAMOS LOS TRES BOTONES ---
        MaterialButton btnLimpiar = findViewById(R.id.btn_limpiar_ambiente);
        MaterialButton btnGrabar = findViewById(R.id.btn_grabar_ambiente);
        MaterialButton btnBorrar = findViewById(R.id.btn_borrar_ambiente);

        recyclerView = findViewById(R.id.recycler_view_ambientes);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        ambientesList = new ArrayList<>();
        adapter = new AmbienteAdapter(this, ambientesList);
        recyclerView.setAdapter(adapter);

        tiposAmbiente = tipoAmbienteDAO.listarTiposAmbiente();
        configurarTipoAmbienteSpinner(tiposAmbiente);
        configurarEstadoAmbienteSpinner();

        // --- AHORA ASIGNAMOS LAS TRES ACCIONES ---
        btnLimpiar.setOnClickListener(v -> limpiarCampos());
        btnGrabar.setOnClickListener(v -> grabarAmbiente());
        btnBorrar.setOnClickListener(v -> confirmarBorrarAmbiente());

        adapter.setOnItemClickListener(ambiente -> {
            etId.setText(String.valueOf(ambiente.getId()));
            etNombre.setText(ambiente.getNombre());
            seleccionarTipoEnSpinner(ambiente.getIdTipoAmbiente());
            seleccionarEstadoEnSpinner(ambiente.getEstado());
            etId.setEnabled(false);
            Toast.makeText(this, "Ambiente seleccionado: " + ambiente.getNombre(), Toast.LENGTH_SHORT).show();
        });

        etNombre.setFilters(new InputFilter[] { new InputFilter.AllCaps() });

        listarAmbientes();
    }

    private void configurarTipoAmbienteSpinner(List<TipoAmbiente> tipos) {
        ArrayAdapter<TipoAmbiente> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, tipos);
        spTipoAmbiente.setAdapter(adapter);
    }

    private void configurarEstadoAmbienteSpinner() {
        List<String> estados = Arrays.asList(
                ReservasContract.ESTADO_AMBIENTE_DISPONIBLE,
                ReservasContract.ESTADO_AMBIENTE_RESERVADO,
                ReservasContract.ESTADO_AMBIENTE_SUSPENDIDO
        );
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, estados);
        spEstadoAmbiente.setAdapter(adapter);
    }

    private void seleccionarTipoEnSpinner(long idTipo) {
        if (tiposAmbiente != null) {
            for (TipoAmbiente tipo : tiposAmbiente) {
                if (tipo.getId() == idTipo) {
                    spTipoAmbiente.setText(tipo.toString(), false);
                    return;
                }
            }
        }
    }

    private void seleccionarEstadoEnSpinner(String estado) {
        spEstadoAmbiente.setText(estado, false);
    }

    private void grabarAmbiente() {
        String idStr = etId.getText().toString();
        String nombre = etNombre.getText().toString().trim();
        String tipoTexto = spTipoAmbiente.getText().toString();
        String estadoSeleccionado = spEstadoAmbiente.getText().toString();

        if (nombre.isEmpty() || tipoTexto.isEmpty() || estadoSeleccionado.isEmpty()) {
            Toast.makeText(this, "Todos los campos son obligatorios.", Toast.LENGTH_SHORT).show();
            return;
        }

        TipoAmbiente tipoSeleccionado = null;
        for (TipoAmbiente tipo : tiposAmbiente) {
            if (tipo.toString().equals(tipoTexto)) {
                tipoSeleccionado = tipo;
                break;
            }
        }

        if (tipoSeleccionado == null) {
            Toast.makeText(this, "Debe seleccionar un Tipo de Ambiente válido.", Toast.LENGTH_SHORT).show();
            return;
        }

        Ambiente nuevoAmbiente = new Ambiente();
        nuevoAmbiente.setNombre(nombre.toUpperCase());
        nuevoAmbiente.setIdTipoAmbiente(tipoSeleccionado.getId());
        nuevoAmbiente.setEstado(estadoSeleccionado);

        if (idStr.isEmpty()) {
            long id = ambienteDAO.insertarAmbiente(nuevoAmbiente);
            if (id > 0) {
                Toast.makeText(this, "Ambiente creado con ID: " + id, Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Error al crear ambiente.", Toast.LENGTH_LONG).show();
            }
        } else {
            nuevoAmbiente.setId(Long.parseLong(idStr));
            int filas = ambienteDAO.actualizarAmbiente(nuevoAmbiente);
            if (filas > 0) {
                Toast.makeText(this, "Ambiente ID " + idStr + " actualizado.", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Error al actualizar ambiente.", Toast.LENGTH_LONG).show();
            }
        }

        limpiarCampos();
        listarAmbientes();
    }

    private void confirmarBorrarAmbiente() {
        String idStr = etId.getText().toString();
        if (idStr.isEmpty()) {
            Toast.makeText(this, "Seleccione un ambiente para borrar.", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Confirmar Eliminación")
                .setMessage("¿Está seguro de eliminar el ambiente ID: " + idStr + "?")
                .setPositiveButton("Sí", (dialog, which) -> {
                    int filas = ambienteDAO.eliminarAmbiente(Long.parseLong(idStr));
                    if (filas > 0) {
                        Toast.makeText(this, "Ambiente eliminado.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Error al eliminar. Puede tener reservas asociadas.", Toast.LENGTH_SHORT).show();
                    }
                    limpiarCampos();
                    listarAmbientes();
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void listarAmbientes() {
        List<Ambiente> lista = ambienteDAO.listarAmbientes();
        if (adapter != null) {
            adapter.setDatos(lista);
        }
    }

    private void limpiarCampos() {
        etId.setText("");
        etNombre.setText("");
        spTipoAmbiente.setText("", false);
        spEstadoAmbiente.setText("", false);
        spTipoAmbiente.clearFocus();
        spEstadoAmbiente.clearFocus();
        etId.setEnabled(true);
    }
}