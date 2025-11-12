package alvarez.ef.org;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;

public class UsuarioDAO {
    private final ReservasDbHelper dbHelper;

    public UsuarioDAO(ReservasDbHelper dbHelper) { this.dbHelper = dbHelper; }

    public long insertarUsuarioSeguro(Usuario u, String passwordHash, String salt) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(ReservasContract.Usuario.NOMBRE, u.getNombre());
        cv.put(ReservasContract.Usuario.APELLIDO, u.getApellido());
        cv.put(ReservasContract.Usuario.EMAIL, u.getEmail());
        cv.put(ReservasContract.Usuario.PASSWORD_HASH, passwordHash);
        cv.put(ReservasContract.Usuario.SALT, salt);
        cv.put(ReservasContract.Usuario.FIREBASE_UID, u.getFirebaseUid());
        cv.put(ReservasContract.Usuario.ID_ROL, u.getIdRol());
        return db.insert(ReservasContract.Usuario.T, null, cv);
    }

    public int actualizarHashSiCambia(long id, String passwordHash, String salt) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(ReservasContract.Usuario.PASSWORD_HASH, passwordHash);
        cv.put(ReservasContract.Usuario.SALT, salt);
        return db.update(ReservasContract.Usuario.T, cv,
                ReservasContract.Usuario.ID + "=?",
                new String[]{String.valueOf(id)});
    }

    public int actualizarPerfil(Usuario u) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(ReservasContract.Usuario.NOMBRE, u.getNombre());
        cv.put(ReservasContract.Usuario.APELLIDO, u.getApellido());
        cv.put(ReservasContract.Usuario.ID_ROL, u.getIdRol());
        cv.put(ReservasContract.Usuario.FIREBASE_UID, u.getFirebaseUid());
        return db.update(ReservasContract.Usuario.T, cv,
                ReservasContract.Usuario.EMAIL + "=?",
                new String[]{u.getEmail()});
    }

    public Usuario getByEmail(String email) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String q = "SELECT " +
                ReservasContract.Usuario.ID + ", " +
                ReservasContract.Usuario.NOMBRE + ", " +
                ReservasContract.Usuario.APELLIDO + ", " +
                ReservasContract.Usuario.EMAIL + ", " +
                ReservasContract.Usuario.ID_ROL + ", " +
                ReservasContract.Usuario.FIREBASE_UID +
                " FROM " + ReservasContract.Usuario.T +
                " WHERE " + ReservasContract.Usuario.EMAIL + "=? LIMIT 1";
        Cursor c = db.rawQuery(q, new String[]{email});
        Usuario u = null;
        if (c.moveToFirst()) {
            u = new Usuario();
            u.setId(c.getLong(0));
            u.setNombre(c.getString(1));
            u.setApellido(c.getString(2));
            u.setEmail(c.getString(3));
            u.setIdRol(c.getInt(4));
            u.setFirebaseUid(c.getString(5));
        }
        c.close();
        return u;
    }

    // === MEJORA: listado para el RecyclerView ===
    public List<Usuario> listarUsuarios() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String q = "SELECT " +
                ReservasContract.Usuario.ID + ", " +
                ReservasContract.Usuario.NOMBRE + ", " +
                ReservasContract.Usuario.APELLIDO + ", " +
                ReservasContract.Usuario.EMAIL + ", " +
                ReservasContract.Usuario.ID_ROL + ", " +
                ReservasContract.Usuario.FIREBASE_UID +
                " FROM " + ReservasContract.Usuario.T +
                " ORDER BY " + ReservasContract.Usuario.NOMBRE + " ASC";
        Cursor c = db.rawQuery(q, null);
        List<Usuario> out = new ArrayList<>();
        while (c.moveToNext()) {
            Usuario u = new Usuario();
            u.setId(c.getLong(0));
            u.setNombre(c.getString(1));
            u.setApellido(c.getString(2));
            u.setEmail(c.getString(3));
            u.setIdRol(c.getInt(4));
            u.setFirebaseUid(c.getString(5));
            out.add(u);
        }
        c.close();
        return out;
    }

    public boolean validarLocal(String email, String plainPassword) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String q = "SELECT " + ReservasContract.Usuario.SALT + ", " + ReservasContract.Usuario.PASSWORD_HASH +
                " FROM " + ReservasContract.Usuario.T + " WHERE " + ReservasContract.Usuario.EMAIL + "=? LIMIT 1";
        Cursor c = db.rawQuery(q, new String[]{email});
        boolean ok = false;
        if (c.moveToFirst()) {
            String salt = c.getString(0);
            String hash = c.getString(1);
            ok = (salt != null && hash != null && SecurityUtil.verifyPassword(plainPassword, salt, hash));
        }
        c.close();
        return ok;
    }

    // (opcional) borrar local por ID
    public int borrarPorId(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(ReservasContract.Usuario.T,
                ReservasContract.Usuario.ID + "=?",
                new String[]{String.valueOf(id)});
    }
}
