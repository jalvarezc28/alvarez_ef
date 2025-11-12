package alvarez.ef.org;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public class RolDAO {
    private final ReservasDbHelper dbHelper;

    public RolDAO(ReservasDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /**
     * Obtiene una lista de todos los roles para ser utilizados en un Spinner (e.g., para crear usuario).
     * @return Lista de objetos Rol.
     */
    public List<Rol> obtenerTodos() {
        List<Rol> roles = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                ReservasContract.Rol.ID,
                ReservasContract.Rol.NOMBRE
        };

        Cursor cursor = db.query(
                ReservasContract.Rol.T,
                columns,
                null,
                null,
                null,
                null,
                ReservasContract.Rol.ID
        );

        while (cursor.moveToNext()) {
            Rol rol = new Rol();
            rol.setId(cursor.getLong(cursor.getColumnIndexOrThrow(ReservasContract.Rol.ID)));
            rol.setNombre(cursor.getString(cursor.getColumnIndexOrThrow(ReservasContract.Rol.NOMBRE)));
            roles.add(rol);
        }
        cursor.close();
        return roles;
    }
}