package alvarez.ef.org;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class TipoAmbienteDAO {
    private final ReservasDbHelper dbHelper;

    public TipoAmbienteDAO(ReservasDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /**
     * Obtiene todos los tipos de ambientes para usarlos en un Spinner al crear un Ambiente.
     * @return Lista de objetos TipoAmbiente.
     */
    public List<TipoAmbiente> obtenerTodos() {
        List<TipoAmbiente> tipos = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                ReservasContract.TipoAmbiente.ID,
                ReservasContract.TipoAmbiente.NOMBRE
        };

        Cursor cursor = db.query(
                ReservasContract.TipoAmbiente.T,
                columns,
                null,
                null,
                null,
                null,
                ReservasContract.TipoAmbiente.NOMBRE
        );

        while (cursor.moveToNext()) {
            TipoAmbiente tipo = new TipoAmbiente();
            tipo.setId(cursor.getLong(cursor.getColumnIndexOrThrow(ReservasContract.TipoAmbiente.ID)));
            tipo.setNombre(cursor.getString(cursor.getColumnIndexOrThrow(ReservasContract.TipoAmbiente.NOMBRE)));
            tipos.add(tipo);
        }
        cursor.close();
        return tipos;
    }
    /**
     * Lista todos los tipos de ambiente disponibles en la BD.
     * @return Lista de objetos TipoAmbiente.
     */
    public List<TipoAmbiente> listarTiposAmbiente() {
        List<TipoAmbiente> tipos = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String QUERY = "SELECT " + ReservasContract.TipoAmbiente.ID + ", "
                + ReservasContract.TipoAmbiente.NOMBRE
                + " FROM " + ReservasContract.TipoAmbiente.T
                + " ORDER BY " + ReservasContract.TipoAmbiente.NOMBRE;

        Cursor cursor = db.rawQuery(QUERY, null);

        while (cursor.moveToNext()) {
            TipoAmbiente tipo = new TipoAmbiente();
            tipo.setId(cursor.getLong(0));
            tipo.setNombre(cursor.getString(1));
            tipos.add(tipo);
        }
        cursor.close();
        return tipos;
    }
}