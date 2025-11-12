package alvarez.ef.org;

// --- IMPORTS AÑADIDOS PARA GEOLOCALIZACIÓN ---
import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
// --- FIN IMPORTS AÑADIDOS ---

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class GestionReservasActivity extends AppCompatActivity {

    private EditText etId, etFechaInicio, etFechaFin, etMotivo;
    private AutoCompleteTextView spAmbiente;
    private ReservaDAO reservaDAO;
    private AmbienteDAO ambienteDAO;
    private List<Ambiente> ambientesDisponibles;
    private RecyclerView recyclerView;
    private ReservaAdapter adapter;
    private List<Reserva> reservasList;
    private long usuarioId;
    private int usuarioRol;

    // --- NUEVAS VARIABLES PARA GEOLOCALIZACIÓN ---
    private FusedLocationProviderClient fusedLocationClient;
    private Location lastLocation;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gestion_reservas);

        usuarioId = getIntent().getLongExtra("USUARIO_ID", -1);
        usuarioRol = getIntent().getIntExtra("USUARIO_ROL", -1);

        ReservasDbHelper dbHelper = ReservasDbHelper.getInstance(this);
        reservaDAO = new ReservaDAO(dbHelper);
        ambienteDAO = new AmbienteDAO(dbHelper);

        etId = findViewById(R.id.et_reserva_id);
        spAmbiente = findViewById(R.id.spinner_ambiente_reserva);
        etFechaInicio = findViewById(R.id.et_fecha_inicio);
        etFechaFin = findViewById(R.id.et_fecha_fin);
        etMotivo = findViewById(R.id.et_motivo_reserva);
        Button btnGrabar = findViewById(R.id.btn_grabar_reserva);
        Button btnBorrar = findViewById(R.id.btn_borrar_reserva);

        recyclerView = findViewById(R.id.recycler_view_reservas);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        reservasList = new ArrayList<>();
        adapter = new ReservaAdapter(this, reservasList);
        recyclerView.setAdapter(adapter);

        // --- INICIALIZAR Y SOLICITAR UBICACIÓN ---
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        requestLocationPermissionAndGetLocation();
        // --- FIN INICIALIZACIÓN UBICACIÓN ---

        configurarAmbienteSpinner();

        etFechaInicio.setOnClickListener(v -> mostrarDateTimePicker(etFechaInicio));
        etFechaFin.setOnClickListener(v -> mostrarDateTimePicker(etFechaFin));

        btnGrabar.setOnClickListener(v -> grabarReserva());
        btnBorrar.setOnClickListener(v -> confirmarBorrarReserva());

        adapter.setOnItemClickListener(new ReservaAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Reserva reserva) {
                cargarReservaParaEdicion(reserva);
            }
            @Override
            public void onDeleteClick(Reserva reserva) {
                // No se usa en este diseño
            }
        });

        listarReservas();
    }

    // --- NUEVOS MÉTODOS PARA GEOLOCALIZACIÓN ---
    private void requestLocationPermissionAndGetLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            getCurrentLocation();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocation();
            } else {
                Toast.makeText(this, "Permiso de ubicación denegado. No se registrará la geolocalización.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location != null) {
                            lastLocation = location;
                            Toast.makeText(this, "Ubicación registrada.", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "No se pudo obtener la ubicación actual.", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }
    // --- FIN MÉTODOS GEOLOCALIZACIÓN ---


    private void configurarAmbienteSpinner() {
        ambientesDisponibles = ambienteDAO.listarAmbientesDisponibles();
        ArrayAdapter<Ambiente> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, ambientesDisponibles);
        spAmbiente.setAdapter(adapter);

        if(ambientesDisponibles.isEmpty()){
            Toast.makeText(this, "No hay ambientes DISPONIBLES para reservar.", Toast.LENGTH_LONG).show();
        }
    }

    private void listarReservas() {
        Long filtroUsuario = null;
        if (usuarioRol == ReservasContract.Rol.ID_DOCENTE) {
            filtroUsuario = usuarioId;
        }
        List<Reserva> lista = reservaDAO.listarReservas("TODOS", filtroUsuario);
        adapter.setDatos(lista);
    }

    private void cargarReservaParaEdicion(Reserva reserva) {
        etId.setText(String.valueOf(reserva.getId()));
        etFechaInicio.setText(reserva.getFechaInicio());
        etFechaFin.setText(reserva.getFechaFin());
        etMotivo.setText(reserva.getMotivo());

        for (Ambiente ambiente : ambientesDisponibles) {
            if (ambiente.getId() == reserva.getIdAmbiente()) {
                spAmbiente.setText(ambiente.toString(), false);
                break;
            }
        }
        Toast.makeText(this, "Reserva ID " + reserva.getId() + " cargada. Estado: " + reserva.getEstadoReserva(), Toast.LENGTH_LONG).show();
    }

    private void grabarReserva() {
        if (!validarCampos()) {
            return;
        }

        String ambienteTexto = spAmbiente.getText().toString();
        Ambiente ambienteSeleccionado = null;
        for(Ambiente amb : ambientesDisponibles) {
            if(amb.toString().equals(ambienteTexto)) {
                ambienteSeleccionado = amb;
                break;
            }
        }

        if (ambienteSeleccionado == null) {
            Toast.makeText(this, "ERROR: Seleccione un ambiente válido de la lista.", Toast.LENGTH_SHORT).show();
            return;
        }

        String idStr = etId.getText().toString();
        Reserva nuevaReserva = new Reserva();
        nuevaReserva.setIdAmbiente(ambienteSeleccionado.getId());
        nuevaReserva.setIdUsuario(usuarioId);
        nuevaReserva.setFechaInicio(etFechaInicio.getText().toString());
        nuevaReserva.setFechaFin(etFechaFin.getText().toString());
        nuevaReserva.setMotivo(etMotivo.getText().toString().trim());

        // --- AÑADIR UBICACIÓN AL OBJETO RESERVA ANTES DE GUARDAR ---
        if (lastLocation != null) {
            nuevaReserva.setLat(lastLocation.getLatitude());
            nuevaReserva.setLng(lastLocation.getLongitude());
        } else {
            nuevaReserva.setLat(0.0);
            nuevaReserva.setLng(0.0);
        }

        if (idStr.isEmpty()) {
            boolean exito = reservaDAO.crearReserva(nuevaReserva, usuarioRol);
            if (exito) {
                String estado = (usuarioRol == ReservasContract.Rol.ID_ADMIN) ? "APROBADA" : "PENDIENTE";
                Toast.makeText(this, "Reserva creada con éxito. Estado: " + estado, Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "ERROR: El ambiente no está disponible en ese rango de tiempo.", Toast.LENGTH_LONG).show();
            }
        } else {
            nuevaReserva.setId(Long.parseLong(idStr));
            // La actualización no guardará la ubicación para no sobreescribir la original
            boolean exito = reservaDAO.actualizarReserva(nuevaReserva);
            if (exito) {
                Toast.makeText(this, "Reserva ID " + idStr + " actualizada.", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "ERROR al actualizar. El nuevo horario se solapa con otra reserva.", Toast.LENGTH_LONG).show();
            }
        }

        limpiarCampos();
        configurarAmbienteSpinner();
        listarReservas();
    }

    private void confirmarBorrarReserva() {
        String idStr = etId.getText().toString();
        if (idStr.isEmpty()) {
            Toast.makeText(this, "Seleccione una reserva para borrar.", Toast.LENGTH_SHORT).show();
            return;
        }

        final long idReserva = Long.parseLong(idStr);
        new AlertDialog.Builder(this)
                .setTitle("Confirmar Eliminación")
                .setMessage("¿Desea eliminar la reserva ID: " + idStr + "?")
                .setPositiveButton("Sí", (dialog, which) -> {
                    int filas = reservaDAO.eliminarReserva(idReserva);
                    if (filas > 0) {
                        Toast.makeText(this, "Reserva eliminada.", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Error al eliminar la reserva.", Toast.LENGTH_SHORT).show();
                    }
                    limpiarCampos();
                    configurarAmbienteSpinner();
                    listarReservas();
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void mostrarDateTimePicker(EditText editText) {
        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat(DateTimeUtils.DATE_TIME_FORMAT, Locale.ROOT);
        try {
            if (!editText.getText().toString().isEmpty()) {
                Date date = sdf.parse(editText.getText().toString());
                if (date != null) {
                    calendar.setTime(date);
                }
            }
        } catch (ParseException ignored) {}

        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            new TimePickerDialog(this, (timeView, hourOfDay, minute) -> {
                calendar.set(year, month, dayOfMonth, hourOfDay, minute, 0);
                editText.setText(sdf.format(calendar.getTime()));
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private boolean validarCampos() {
        String inicio = etFechaInicio.getText().toString();
        String fin = etFechaFin.getText().toString();

        if (inicio.isEmpty() || fin.isEmpty() || spAmbiente.getText().toString().isEmpty()) {
            Toast.makeText(this, "Seleccione Ambiente y ambas fechas.", Toast.LENGTH_SHORT).show();
            return false;
        }

        SimpleDateFormat sdf = new SimpleDateFormat(DateTimeUtils.DATE_TIME_FORMAT, Locale.ROOT);
        try {
            Date fechaInicio = sdf.parse(inicio);
            Date fechaFin = sdf.parse(fin);
            if (fechaInicio != null && fechaFin != null && !fechaFin.after(fechaInicio)) {
                Toast.makeText(this, "La fecha de fin debe ser posterior a la de inicio.", Toast.LENGTH_LONG).show();
                return false;
            }
        } catch (ParseException e) {
            Toast.makeText(this, "Formato de fecha/hora inválido.", Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }

    private void limpiarCampos() {
        etId.setText("");
        etFechaInicio.setText("");
        etFechaFin.setText("");
        etMotivo.setText("");
        spAmbiente.setText("", false);
        spAmbiente.clearFocus();
    }
}