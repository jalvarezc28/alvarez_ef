package alvarez.ef.org;

import android.provider.BaseColumns;

public final class ReservasContract {
    // Info General de la BD
    public static final String DB_NAME = "reservas_ambientes.db";

    // === Subimos versión por nuevas columnas (lat/lng) ===
    public static final int DB_VERSION = 3;

    // Constantes de Estados
    public static final String ESTADO_AMBIENTE_DISPONIBLE = "DISPONIBLE";
    public static final String ESTADO_AMBIENTE_RESERVADO = "RESERVADO";
    public static final String ESTADO_AMBIENTE_SUSPENDIDO = "SUSPENDIDO";

    public static final String ESTADO_RESERVA_PENDIENTE = "PENDIENTE";
    public static final String ESTADO_RESERVA_APROBADA = "APROBADA";
    public static final String ESTADO_RESERVA_RECHAZADA = "RECHAZADA";
    public static final String ESTADO_RESERVA_CANCELADA = "CANCELADA";

    // Tabla ROL
    public static class Rol implements BaseColumns {
        public static final String T = "rol";
        public static final String ID = BaseColumns._ID;
        public static final String NOMBRE = "nombre";
        public static final int ID_ADMIN = 1;
        public static final int ID_DOCENTE = 2;
    }

    // Tabla USUARIO
    public static class Usuario implements BaseColumns {
        public static final String T = "usuario";
        public static final String ID = BaseColumns._ID;
        public static final String NOMBRE = "nombre";
        public static final String APELLIDO = "apellido";
        public static final String EMAIL = "email"; // Campo de login
        public static final String CONTRASENA = "contrasena";
        // === Almacenamiento seguro
        public static final String PASSWORD_HASH = "password_hash";
        public static final String SALT = "salt";
        public static final String ID_ROL = "id_rol";
        // (Opcional) campo uid de Firebase para vincular
        public static final String FIREBASE_UID = "firebase_uid";
    }

    // Tabla TIPO_AMBIENTE
    public static class TipoAmbiente implements BaseColumns {
        public static final String T = "tipo_ambiente";
        public static final String ID = BaseColumns._ID;
        public static final String NOMBRE = "nombre"; // Aula, Laboratorio, etc.
    }

    // Tabla AMBIENTE
    public static class Ambiente implements BaseColumns {
        public static final String T = "ambiente";
        public static final String ID = BaseColumns._ID;
        public static final String NOMBRE = "nombre"; // Laboratorio A301 (en MAYUSCULAS)
        public static final String ID_TIPO_AMBIENTE = "id_tipo_ambiente";
        public static final String ESTADO = "estado"; // DISPONIBLE, RESERVADO, SUSPENDIDO
    }

    // Tabla RESERVA
    public static class Reserva implements BaseColumns {
        public static final String T = "reserva";
        public static final String ID = BaseColumns._ID;
        public static final String ID_AMBIENTE = "id_ambiente";
        public static final String ID_USUARIO = "id_usuario";
        public static final String FECHA_INICIO = "fecha_inicio"; // DATETIME
        public static final String FECHA_FIN = "fecha_fin"; // DATETIME
        public static final String MOTIVO = "motivo";
        public static final String ESTADO_RESERVA = "estado_reserva"; // PENDIENTE, APROBADA, etc.
        // === geolocalización de creación
        public static final String LAT = "lat";
        public static final String LNG = "lng";
    }
}