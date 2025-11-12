package alvarez.ef.org;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
public class AmbienteDAO {
    private final ReservasDbHelper dbHelper;

    public AmbienteDAO(ReservasDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    // --- Métodos CRUD (Gestión de Ambientes - Admin) ---
    /**
     * Obtiene solo los ambientes que están en estado DISPONIBLE.
     * La consulta une Ambiente y TipoAmbiente.
     * @return Lista de objetos Ambiente.
     */
    public List<Ambiente> listarAmbientesDisponibles() {
        List<Ambiente> ambientes = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Consulta usando JOIN para obtener el nombre del TipoAmbiente (T.nombre)
        // FILTRANDO por ESTADO = DISPONIBLE
        String QUERY = "SELECT A." + ReservasContract.Ambiente.ID + ", "
                + "A." + ReservasContract.Ambiente.NOMBRE + ", "
                + "T." + ReservasContract.TipoAmbiente.NOMBRE + ", "
                + "A." + ReservasContract.Ambiente.ESTADO + ", "
                + "A." + ReservasContract.Ambiente.ID_TIPO_AMBIENTE
                + " FROM " + ReservasContract.Ambiente.T + " A"
                + " INNER JOIN " + ReservasContract.TipoAmbiente.T + " T ON A." + ReservasContract.Ambiente.ID_TIPO_AMBIENTE + " = T." + ReservasContract.TipoAmbiente.ID
                + " WHERE A." + ReservasContract.Ambiente.ESTADO + " = ?" // <--- FILTRO CLAVE
                + " ORDER BY A." + ReservasContract.Ambiente.NOMBRE;

        Cursor cursor = db.rawQuery(QUERY, new String[]{ReservasContract.ESTADO_AMBIENTE_DISPONIBLE});

        while (cursor.moveToNext()) {
            Ambiente a = new Ambiente();
            a.setId(cursor.getLong(0));
            a.setNombre(cursor.getString(1));
            a.setNombreTipoAmbiente(cursor.getString(2));
            a.setEstado(cursor.getString(3));
            a.setIdTipoAmbiente(cursor.getLong(4));
            ambientes.add(a);
        }
        cursor.close();
        return ambientes;
    }
    /**
     * Inserta un nuevo ambiente con estado inicial DISPONIBLE y nombre en MAYÚSCULAS.
     * @param ambiente El objeto Ambiente a insertar.
     * @return El ID de la nueva fila, o -1 si hubo un error.
     */
    public long insertarAmbiente(Ambiente ambiente) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction(); // <-- INICIAR TRANSACCIÓN
        long id = -1;

        try {
            ContentValues values = new ContentValues();
            values.put(ReservasContract.Ambiente.NOMBRE, ambiente.getNombre().toUpperCase());
            values.put(ReservasContract.Ambiente.ID_TIPO_AMBIENTE, ambiente.getIdTipoAmbiente());
            values.put(ReservasContract.Ambiente.ESTADO, ReservasContract.ESTADO_AMBIENTE_DISPONIBLE);

            id = db.insert(ReservasContract.Ambiente.T, null, values);

            if (id != -1) {
                db.setTransactionSuccessful(); // <-- ÉXITO
            }
        } catch (Exception e) {
            // MOSTRAR LA EXCEPCIÓN REAL EN LOGCAT
            Log.e("AmbienteDAO", "Error al insertar ambiente: " + e.getMessage());
        } finally {
            db.endTransaction(); // <-- FINALIZAR TRANSACCIÓN
        }
        return id;
    }

    /**
     * Actualiza un ambiente existente.
     * @param ambiente El objeto Ambiente con los datos actualizados.
     * @return El número de filas afectadas.
     */
    public int actualizarAmbiente(Ambiente ambiente) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ReservasContract.Ambiente.NOMBRE, ambiente.getNombre().toUpperCase());
        values.put(ReservasContract.Ambiente.ID_TIPO_AMBIENTE, ambiente.getIdTipoAmbiente());
        values.put(ReservasContract.Ambiente.ESTADO, ambiente.getEstado());

        String selection = ReservasContract.Ambiente.ID + " = ?";
        String[] selectionArgs = {String.valueOf(ambiente.getId())};

        return db.update(
                ReservasContract.Ambiente.T,
                values,
                selection,
                selectionArgs
        );
    }

    /**
     * Elimina un ambiente por su ID.
     * @param id El ID del ambiente a eliminar.
     * @return El número de filas eliminadas.
     */
    public int eliminarAmbiente(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String selection = ReservasContract.Ambiente.ID + " = ?";
        String[] selectionArgs = {String.valueOf(id)};

        return db.delete(
                ReservasContract.Ambiente.T,
                selection,
                selectionArgs
        );
    }

    /**
     * Lista todos los ambientes junto a su tipo.
     * Muestra: ID + "TipoNombre AmbienteNombre" (Ej: 1 - Laboratorio A301).
     * @return Lista de objetos Ambiente para listados.
     */
    public List<Ambiente> listarAmbientes() {
        List<Ambiente> ambientes = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String QUERY = "SELECT A." + ReservasContract.Ambiente.ID + ", A." + ReservasContract.Ambiente.NOMBRE + ", T." + ReservasContract.TipoAmbiente.NOMBRE + ", A." + ReservasContract.Ambiente.ESTADO + ", A." + ReservasContract.Ambiente.ID_TIPO_AMBIENTE
                + " FROM " + ReservasContract.Ambiente.T + " A"
                + " INNER JOIN " + ReservasContract.TipoAmbiente.T + " T ON A." + ReservasContract.Ambiente.ID_TIPO_AMBIENTE + " = T." + ReservasContract.TipoAmbiente.ID
                + " ORDER BY A." + ReservasContract.Ambiente.NOMBRE;

        Cursor cursor = db.rawQuery(QUERY, null);
        while (cursor.moveToNext()) {
            Ambiente a = new Ambiente();
            a.setId(cursor.getLong(0));
            a.setNombre(cursor.getString(1));
            a.setNombreTipoAmbiente(cursor.getString(2));
            a.setEstado(cursor.getString(3));
            a.setIdTipoAmbiente(cursor.getLong(4));
            ambientes.add(a);
        }
        cursor.close();
        return ambientes;
    }

    /**
     * Actualiza el estado de un ambiente específico (e.g., a RESERVADO o DISPONIBLE).
     * @param idAmbiente ID del ambiente.
     * @param estado El nuevo estado (DISPONIBLE, RESERVADO, SUSPENDIDO).
     * @return El número de filas afectadas.
     */
    public int actualizarEstadoAmbiente(long idAmbiente, String estado) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ReservasContract.Ambiente.ESTADO, estado);

        String selection = ReservasContract.Ambiente.ID + " = ?";
        String[] selectionArgs = {String.valueOf(idAmbiente)};

        return db.update(ReservasContract.Ambiente.T, values, selection, selectionArgs);
    }
}