package alvarez.ef.org;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

public class ReservasDbHelper extends SQLiteOpenHelper {

    // Utiliza el patrón Singleton para asegurar que solo haya una instancia de la BD.
    private static volatile ReservasDbHelper INSTANCE;

    public static ReservasDbHelper getInstance(Context ctx) {
        if (INSTANCE == null) {
            synchronized (ReservasDbHelper.class) {
                if (INSTANCE == null) {
                    // Se usa getApplicationContext() para evitar fugas de memoria (Memory Leaks)
                    INSTANCE = new ReservasDbHelper(ctx.getApplicationContext());
                }
            }
        }
        return INSTANCE;
    }

    private ReservasDbHelper(Context context) {
        super(context, ReservasContract.DB_NAME, null, ReservasContract.DB_VERSION);
    }

    @Override public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Habilitar las restricciones de clave foránea antes de abrir la BD
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.beginTransaction();
        try {
            // 1. Creación de Tablas

            // Tabla ROL
            String CREATE_TABLE_ROLES = "CREATE TABLE " + ReservasContract.Rol.T + " ("
                    + ReservasContract.Rol.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + ReservasContract.Rol.NOMBRE + " TEXT UNIQUE NOT NULL)";
            db.execSQL(CREATE_TABLE_ROLES);

            // Tabla TIPO_AMBIENTE
            String CREATE_TABLE_TIPO_AMBIENTE = "CREATE TABLE " + ReservasContract.TipoAmbiente.T + " ("
                    + ReservasContract.TipoAmbiente.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + ReservasContract.TipoAmbiente.NOMBRE + " TEXT UNIQUE NOT NULL)";
            db.execSQL(CREATE_TABLE_TIPO_AMBIENTE);

            // Tabla USUARIO (FK: ROL)
            String CREATE_TABLE_USUARIOS = "CREATE TABLE " + ReservasContract.Usuario.T + " ("+
                    ReservasContract.Usuario.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    ReservasContract.Usuario.NOMBRE + " TEXT NOT NULL, " +
                    ReservasContract.Usuario.APELLIDO + " TEXT NOT NULL, " +
                    ReservasContract.Usuario.EMAIL + " TEXT UNIQUE NOT NULL, " +
                    ReservasContract.Usuario.CONTRASENA + " TEXT, " + // legado
                    ReservasContract.Usuario.PASSWORD_HASH + " TEXT, " +
                    ReservasContract.Usuario.SALT + " TEXT, " +
                    ReservasContract.Usuario.FIREBASE_UID + " TEXT, " +
                    ReservasContract.Usuario.ID_ROL + " INTEGER NOT NULL, " +
                    "FOREIGN KEY(" + ReservasContract.Usuario.ID_ROL + ") REFERENCES " +
                    ReservasContract.Rol.T + "(" + ReservasContract.Rol.ID + "))";
            db.execSQL(CREATE_TABLE_USUARIOS);

            // Tabla AMBIENTE (FK: TIPO_AMBIENTE)
            String CREATE_TABLE_AMBIENTE = "CREATE TABLE " + ReservasContract.Ambiente.T + " ("
                    + ReservasContract.Ambiente.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + ReservasContract.Ambiente.NOMBRE + " TEXT UNIQUE NOT NULL, "
                    + ReservasContract.Ambiente.ID_TIPO_AMBIENTE + " INTEGER NOT NULL, "
                    + ReservasContract.Ambiente.ESTADO + " TEXT NOT NULL, " // Ej: DISPONIBLE, RESERVADO, SUSPENDIDO
                    + "FOREIGN KEY (" + ReservasContract.Ambiente.ID_TIPO_AMBIENTE + ") REFERENCES " + ReservasContract.TipoAmbiente.T + "(" + ReservasContract.TipoAmbiente.ID + "))";
            db.execSQL(CREATE_TABLE_AMBIENTE);

            // Tabla RESERVA (FKs: AMBIENTE, USUARIO)
            String CREATE_TABLE_RESERVA = "CREATE TABLE " + ReservasContract.Reserva.T + " (" +
                    ReservasContract.Reserva.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    ReservasContract.Reserva.ID_AMBIENTE + " INTEGER NOT NULL, " +
                    ReservasContract.Reserva.ID_USUARIO + " INTEGER NOT NULL, " +
                    ReservasContract.Reserva.FECHA_INICIO + " DATETIME NOT NULL, " +
                    ReservasContract.Reserva.FECHA_FIN + " DATETIME NOT NULL, " +
                    ReservasContract.Reserva.MOTIVO + " TEXT, " +
                    ReservasContract.Reserva.ESTADO_RESERVA + " TEXT NOT NULL, " +
                    ReservasContract.Reserva.LAT + " REAL, " +
                    ReservasContract.Reserva.LNG + " REAL, " +
                    "FOREIGN KEY(" + ReservasContract.Reserva.ID_AMBIENTE + ") REFERENCES " +
                    ReservasContract.Ambiente.T + "(" + ReservasContract.Ambiente.ID + "), " +
                    "FOREIGN KEY(" + ReservasContract.Reserva.ID_USUARIO + ") REFERENCES " +
                    ReservasContract.Usuario.T + "(" + ReservasContract.Usuario.ID + "))";
            db.execSQL(CREATE_TABLE_RESERVA);

            db.execSQL("CREATE INDEX IF NOT EXISTS idx_reserva_amb ON " + ReservasContract.Reserva.T +
                    "(" + ReservasContract.Reserva.ID_AMBIENTE + ")");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_reserva_fechas ON " + ReservasContract.Reserva.T +
                    "(" + ReservasContract.Reserva.FECHA_INICIO + "," + ReservasContract.Reserva.FECHA_FIN + ")");

            // 2. Carga Inicial de Datos Estáticos

            // Roles
            db.execSQL("INSERT INTO " + ReservasContract.Rol.T + " (" + ReservasContract.Rol.NOMBRE + ") VALUES ('Administrador'), ('Docente')");

            // Tipos de Ambiente
            db.execSQL("INSERT INTO " + ReservasContract.TipoAmbiente.T + " (" + ReservasContract.TipoAmbiente.NOMBRE + ") VALUES ('Aula'), ('Laboratorio'), ('Taller'), ('Auditorio'), ('Espacio clases Virtuales')");

            // 3. Usuarios Iniciales (Admin y Docente)

            // Usuario Administrador
            ContentValues adminUser = new ContentValues();
            adminUser.put(ReservasContract.Usuario.NOMBRE, "Jonathan");
            adminUser.put(ReservasContract.Usuario.APELLIDO, "Alvarez");
            adminUser.put(ReservasContract.Usuario.EMAIL, "jalvarez@correo.org");
            adminUser.put(ReservasContract.Usuario.CONTRASENA, "admin123");
            adminUser.put(ReservasContract.Usuario.ID_ROL, ReservasContract.Rol.ID_ADMIN); // ID 1 = Administrador
            db.insert(ReservasContract.Usuario.T, null, adminUser);

            // Usuario Docente
            ContentValues docenteUser = new ContentValues();
            docenteUser.put(ReservasContract.Usuario.NOMBRE, "Luis");
            docenteUser.put(ReservasContract.Usuario.APELLIDO, "Perez");
            docenteUser.put(ReservasContract.Usuario.EMAIL, "lperez@correo.org");
            docenteUser.put(ReservasContract.Usuario.CONTRASENA, "pass123");
            docenteUser.put(ReservasContract.Usuario.ID_ROL, ReservasContract.Rol.ID_DOCENTE); // ID 2 = Docente
            db.insert(ReservasContract.Usuario.T, null, docenteUser);

            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e("ReservasDbHelper", "Error durante onCreate: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v2 ya añadía LAT/LNG e índices
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + ReservasContract.Reserva.T + " ADD COLUMN " + ReservasContract.Reserva.LAT + " REAL");
            db.execSQL("ALTER TABLE " + ReservasContract.Reserva.T + " ADD COLUMN " + ReservasContract.Reserva.LNG + " REAL");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_reserva_amb ON " + ReservasContract.Reserva.T +
                    "(" + ReservasContract.Reserva.ID_AMBIENTE + ")");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_reserva_fechas ON " + ReservasContract.Reserva.T +
                    "(" + ReservasContract.Reserva.FECHA_INICIO + "," + ReservasContract.Reserva.FECHA_FIN + ")");
        }
        // === MEJORA v3: columnas para hash+salt y firebase_uid
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + ReservasContract.Usuario.T + " ADD COLUMN " + ReservasContract.Usuario.PASSWORD_HASH + " TEXT");
            db.execSQL("ALTER TABLE " + ReservasContract.Usuario.T + " ADD COLUMN " + ReservasContract.Usuario.SALT + " TEXT");
            db.execSQL("ALTER TABLE " + ReservasContract.Usuario.T + " ADD COLUMN " + ReservasContract.Usuario.FIREBASE_UID + " TEXT");
        }
    }
}
