package alvarez.ef.org;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReservaDAO {
    private final ReservasDbHelper dbHelper;
    private final AmbienteDAO ambienteDAO;

    public ReservaDAO(ReservasDbHelper dbHelper) {
        this.dbHelper = dbHelper;
        this.ambienteDAO = new AmbienteDAO(dbHelper);
    }

    // --- Lógica de Creación (Núcleo) ---

    /**
     * Crea una reserva y actualiza el estado del ambiente si es necesario.
     * @param reserva Objeto Reserva.
     * @param idRolUsuario ID del rol del usuario que crea la reserva (Admin=1, Docente=2).
     * @return true si la reserva fue creada con éxito y no hay solapamiento.
     */
    public boolean crearReserva(Reserva reserva, int idRolUsuario) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        boolean exito = false;
        String estadoReserva;
        String estadoAmbiente;

        // 1. Determinar estados según el ROL
        if (idRolUsuario == ReservasContract.Rol.ID_ADMIN) {
            estadoReserva = ReservasContract.ESTADO_RESERVA_APROBADA;
            estadoAmbiente = ReservasContract.ESTADO_AMBIENTE_RESERVADO;
        } else { // ROL DOCENTE
            estadoReserva = ReservasContract.ESTADO_RESERVA_PENDIENTE;
            estadoAmbiente = ReservasContract.ESTADO_AMBIENTE_DISPONIBLE; // El ambiente NO se reserva hasta que el admin aprueba
        }

        try {
            // 2. Verificar solapamiento (solo con reservas APROBADAS)
            if (isAmbienteDisponible(db, reserva)) {
                ContentValues values = new ContentValues();
                values.put(ReservasContract.Reserva.ID_AMBIENTE, reserva.getIdAmbiente());
                values.put(ReservasContract.Reserva.ID_USUARIO, reserva.getIdUsuario());
                values.put(ReservasContract.Reserva.FECHA_INICIO, reserva.getFechaInicio());
                values.put(ReservasContract.Reserva.FECHA_FIN, reserva.getFechaFin());
                values.put(ReservasContract.Reserva.MOTIVO, reserva.getMotivo());
                values.put(ReservasContract.Reserva.ESTADO_RESERVA, estadoReserva);
                values.put(ReservasContract.Reserva.LAT, reserva.getLat());
                values.put(ReservasContract.Reserva.LNG, reserva.getLng());
                long id = db.insert(ReservasContract.Reserva.T, null, values);

                if (id != -1) {
                    // 3. Si la reserva se APROBÓ (Admin), actualiza el estado del ambiente a RESERVADO
                    if (estadoReserva.equals(ReservasContract.ESTADO_RESERVA_APROBADA)) {
                        ambienteDAO.actualizarEstadoAmbiente(reserva.getIdAmbiente(), estadoAmbiente);
                    }
                    db.setTransactionSuccessful();
                    exito = true;
                }
            } else {
                Log.w("ReservaDAO", "Solapamiento detectado. No se creó la reserva.");
                exito = false;
            }
        } catch (Exception e) {
            Log.e("ReservaDAO", "Error al crear reserva: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
        return exito;
    }

    /**
     * Actualiza una reserva existente, con validación de solapamiento.
     * @param reserva Objeto Reserva con el ID.
     * @return true si la reserva fue actualizada con éxito, false si hubo un error o hay solapamiento.
     */
    public boolean actualizarReserva(Reserva reserva) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        int rowsUpdated = 0;

        try {
            // 1. Verificar solapamiento (se excluye la propia reserva)
            if (isAmbienteDisponible(db, reserva)) {
                ContentValues values = new ContentValues();
                values.put(ReservasContract.Reserva.ID_AMBIENTE, reserva.getIdAmbiente());
                values.put(ReservasContract.Reserva.FECHA_INICIO, reserva.getFechaInicio());
                values.put(ReservasContract.Reserva.FECHA_FIN, reserva.getFechaFin());
                values.put(ReservasContract.Reserva.MOTIVO, reserva.getMotivo());
                // NOTA: El ESTADO no se actualiza aquí (se hace en la función de APROBAR)

                String selection = ReservasContract.Reserva.ID + " = ?";
                String[] selectionArgs = { String.valueOf(reserva.getId()) };

                rowsUpdated = db.update(ReservasContract.Reserva.T, values, selection, selectionArgs);

                if (rowsUpdated > 0) {
                    db.setTransactionSuccessful();
                }
            } else {
                Log.w("ReservaDAO", "Ambiente no disponible para actualizar en ese rango.");
                return false;
            }
        } catch (Exception e) {
            Log.e("ReservaDAO", "Error al actualizar reserva: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
        return rowsUpdated > 0;
    }


    /**
     * Lista reservas, permitiendo filtrar por estado y por ID de usuario.
     * @param estadoFiltro Estado a filtrar (ej: APROBADA, PENDIENTE) o "TODOS".
     * @param idUsuarioFiltro ID del usuario para filtrar, o null para todos los usuarios.
     * @return Lista de objetos Reserva.
     */
    public List<Reserva> listarReservas(String estadoFiltro, Long idUsuarioFiltro) {
        List<Reserva> reservas = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Consulta usando JOIN para obtener NombreAmbiente y NombreUsuario
        String QUERY = "SELECT R." + ReservasContract.Reserva.ID + ", "
                + "A." + ReservasContract.Ambiente.NOMBRE + ", " // 1: Nombre Ambiente
                + "T." + ReservasContract.TipoAmbiente.NOMBRE + ", " // 2: Nombre Tipo
                + "U." + ReservasContract.Usuario.NOMBRE + ", " // 3: Nombre Usuario
                + "U." + ReservasContract.Usuario.APELLIDO + ", " // 4: Apellido Usuario
                + "R." + ReservasContract.Reserva.FECHA_INICIO + ", " // 5
                + "R." + ReservasContract.Reserva.FECHA_FIN + ", " // 6
                + "R." + ReservasContract.Reserva.MOTIVO + ", " // 7
                + "R." + ReservasContract.Reserva.ESTADO_RESERVA + ", " // 8
                + "R." + ReservasContract.Reserva.ID_AMBIENTE + " " // 9
                + " FROM " + ReservasContract.Reserva.T + " R"
                + " INNER JOIN " + ReservasContract.Ambiente.T + " A ON R." + ReservasContract.Reserva.ID_AMBIENTE + " = A." + ReservasContract.Ambiente.ID
                + " INNER JOIN " + ReservasContract.TipoAmbiente.T + " T ON A." + ReservasContract.Ambiente.ID_TIPO_AMBIENTE + " = T." + ReservasContract.TipoAmbiente.ID
                + " INNER JOIN " + ReservasContract.Usuario.T + " U ON R." + ReservasContract.Reserva.ID_USUARIO + " = U." + ReservasContract.Usuario.ID;

        List<String> whereClauses = new ArrayList<>();
        List<String> whereArgs = new ArrayList<>();

        // Agregar filtro de estado
        if (estadoFiltro != null && !estadoFiltro.equals("TODOS")) {
            whereClauses.add("R." + ReservasContract.Reserva.ESTADO_RESERVA + " = ?");
            whereArgs.add(estadoFiltro);
        }

        // Agregar filtro de usuario (para Docentes)
        if (idUsuarioFiltro != null && idUsuarioFiltro != -1) {
            whereClauses.add("R." + ReservasContract.Reserva.ID_USUARIO + " = ?");
            whereArgs.add(String.valueOf(idUsuarioFiltro));
        }

        // Construir la cláusula WHERE final
        if (!whereClauses.isEmpty()) {
            QUERY += " WHERE " + String.join(" AND ", whereClauses);
        }

        QUERY += " ORDER BY R." + ReservasContract.Reserva.FECHA_INICIO + " DESC";


        Cursor cursor = db.rawQuery(QUERY, whereArgs.toArray(new String[0]));

        while (cursor.moveToNext()) {
            Reserva r = new Reserva();
            r.setId(cursor.getLong(0));
            // Nombre Ambiente: Tipo + Nombre (Ej: Laboratorio A301)
            r.setNombreAmbiente(cursor.getString(2) + " " + cursor.getString(1));
            // Nombre Usuario: Nombre + Apellido
            r.setNombreUsuario(cursor.getString(3) + " " + cursor.getString(4));
            r.setFechaInicio(cursor.getString(5));
            r.setFechaFin(cursor.getString(6));
            r.setMotivo(cursor.getString(7));
            r.setEstadoReserva(cursor.getString(8));
            r.setIdAmbiente(cursor.getLong(9));
            reservas.add(r);
        }
        cursor.close();
        return reservas;
    }


    /**
     * Elimina una reserva (dar de baja). Si la reserva estaba APROBADA, el ambiente vuelve a DISPONIBLE.
     */
    public int eliminarReserva(long idReserva) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        int rowsDeleted = 0;

        try {
            Reserva reserva = getReservaById(idReserva);

            // 1. Eliminar la reserva
            String selection = ReservasContract.Reserva.ID + " = ?";
            String[] selectionArgs = {String.valueOf(idReserva)};
            rowsDeleted = db.delete(ReservasContract.Reserva.T, selection, selectionArgs);

            if (rowsDeleted > 0 && reserva != null && reserva.getEstadoReserva().equals(ReservasContract.ESTADO_RESERVA_APROBADA)) {
                // 2. Si la reserva estaba APROBADA, el ambiente vuelve a DISPONIBLE.
                ambienteDAO.actualizarEstadoAmbiente(reserva.getIdAmbiente(), ReservasContract.ESTADO_AMBIENTE_DISPONIBLE);
            }

            if (rowsDeleted > 0) {
                db.setTransactionSuccessful();
            }
        } catch (Exception e) {
            Log.e("ReservaDAO", "Error eliminando reserva: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
        return rowsDeleted;
    }


    /**
     * Método auxiliar para obtener una reserva por ID.
     */
    public Reserva getReservaById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Reserva reserva = null;
        String query = "SELECT R." + ReservasContract.Reserva.ID_AMBIENTE + ", R." + ReservasContract.Reserva.FECHA_INICIO + ", R." + ReservasContract.Reserva.FECHA_FIN + ", R." + ReservasContract.Reserva.ESTADO_RESERVA
                + " FROM " + ReservasContract.Reserva.T + " R WHERE R." + ReservasContract.Reserva.ID + " = ?";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(id)});

        if (cursor.moveToFirst()) {
            reserva = new Reserva();
            reserva.setId(id);
            reserva.setIdAmbiente(cursor.getLong(0));
            reserva.setFechaInicio(cursor.getString(1));
            reserva.setFechaFin(cursor.getString(2));
            reserva.setEstadoReserva(cursor.getString(3));
        }
        cursor.close();
        return reserva;
    }

    /**
     * Verifica si un ambiente está disponible en el rango de fechas.
     * Solo se solapa con reservas que ya están APROBADAS.
     */
    private boolean isAmbienteDisponible(SQLiteDatabase db, Reserva reserva) {
        // Formato de fecha/hora para la consulta SQL
        SimpleDateFormat sdf = new SimpleDateFormat(DateTimeUtils.DATE_TIME_FORMAT, Locale.getDefault());
        String fechaInicio = reserva.getFechaInicio();
        String fechaFin = reserva.getFechaFin();

        // Consulta para encontrar cualquier reserva APROBADA que se solape con el nuevo rango.
        // Se excluye la reserva actual si se está EDITANDO.
        String excludeCurrent = (reserva.getId() > 0) ? " AND " + ReservasContract.Reserva.ID + " != " + reserva.getId() : "";

        String countQuery = "SELECT COUNT(*) FROM " + ReservasContract.Reserva.T
                + " WHERE " + ReservasContract.Reserva.ID_AMBIENTE + " = ?"
                + " AND " + ReservasContract.Reserva.ESTADO_RESERVA + " = '" + ReservasContract.ESTADO_RESERVA_APROBADA + "'"
                + excludeCurrent
                + " AND ( "
                // Solapamiento: el nuevo inicio está entre una reserva existente
                + "('" + fechaInicio + "' BETWEEN " + ReservasContract.Reserva.FECHA_INICIO + " AND " + ReservasContract.Reserva.FECHA_FIN + ")"
                // Solapamiento: el nuevo fin está entre una reserva existente
                + " OR ('" + fechaFin + "' BETWEEN " + ReservasContract.Reserva.FECHA_INICIO + " AND " + ReservasContract.Reserva.FECHA_FIN + ")"
                // Solapamiento: la reserva existente está contenida completamente dentro del nuevo rango
                + " OR (" + ReservasContract.Reserva.FECHA_INICIO + " BETWEEN '" + fechaInicio + "' AND '" + fechaFin + "')"
                // Solapamiento: el nuevo rango contiene completamente a la reserva existente
                + " OR (" + ReservasContract.Reserva.FECHA_FIN + " BETWEEN '" + fechaInicio + "' AND '" + fechaFin + "')"
                + " )";

        Cursor cursor = db.rawQuery(countQuery, new String[]{String.valueOf(reserva.getIdAmbiente())});

        boolean isAvailable = true;
        if (cursor.moveToFirst()) {
            if (cursor.getInt(0) > 0) {
                isAvailable = false; // Se encontró solapamiento con al menos una reserva APROBADA
            }
        }
        cursor.close();
        return isAvailable;
    }

    /**
     * Actualiza el estado de una reserva y maneja la lógica de estado del ambiente.
     * Esto se usa principalmente para APROBAR reservas PENDIENTES.
     * @param idReserva ID de la reserva a actualizar.
     * @param nuevoEstado El nuevo estado (Ej: APROBADA, RECHAZADA, CANCELADA).
     * @return El número de filas de reserva afectadas (debería ser 1 o 0).
     */
    public int actualizarEstado(long idReserva, String nuevoEstado) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        int rowsAffected = 0;

        try {
            Reserva reserva = getReservaById(idReserva); // Se asume que getReservaById existe y funciona

            if (reserva == null) {
                Log.e("ReservaDAO", "No se encontró la reserva con ID: " + idReserva);
                return 0;
            }

            // 1. Actualizar el estado de la reserva
            ContentValues values = new ContentValues();
            values.put(ReservasContract.Reserva.ESTADO_RESERVA, nuevoEstado);

            String selection = ReservasContract.Reserva.ID + " = ?";
            String[] selectionArgs = {String.valueOf(idReserva)};

            rowsAffected = db.update(ReservasContract.Reserva.T, values, selection, selectionArgs);

            // 2. Lógica para actualizar el estado del Ambiente:
            // Si la reserva ha sido APROBADA, el ambiente debe pasar a RESERVADO.
            if (rowsAffected > 0 && nuevoEstado.equals(ReservasContract.ESTADO_RESERVA_APROBADA)) {
                ambienteDAO.actualizarEstadoAmbiente(reserva.getIdAmbiente(), ReservasContract.ESTADO_AMBIENTE_RESERVADO);
            }
            // Lógica adicional (opcional):
            // Si el estado pasa a RECHAZADA o CANCELADA, el ambiente debería volver a DISPONIBLE (solo si estaba RESERVADO).
            // Esto ya está cubierto en el método eliminarReserva, pero es buena práctica para otros cambios de estado.
            else if (rowsAffected > 0 && (nuevoEstado.equals(ReservasContract.ESTADO_RESERVA_RECHAZADA) || nuevoEstado.equals(ReservasContract.ESTADO_RESERVA_CANCELADA))) {
                if (reserva.getEstadoReserva().equals(ReservasContract.ESTADO_RESERVA_APROBADA)) {
                    ambienteDAO.actualizarEstadoAmbiente(reserva.getIdAmbiente(), ReservasContract.ESTADO_AMBIENTE_DISPONIBLE);
                }
            }


            if (rowsAffected > 0) {
                db.setTransactionSuccessful();
            }

        } catch (Exception e) {
            Log.e("ReservaDAO", "Error actualizando estado de reserva: " + e.getMessage());
        } finally {
            db.endTransaction();
        }
        return rowsAffected;
    }
}