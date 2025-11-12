package alvarez.ef.org;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ReservaAdapter extends RecyclerView.Adapter<ReservaAdapter.ReservaViewHolder> {

    private final List<Reserva> reservasList;
    private final Context context;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Reserva reserva);
        void onDeleteClick(Reserva reserva);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public ReservaAdapter(Context context, List<Reserva> reservasList) {
        this.context = context;
        this.reservasList = reservasList;
    }

    @NonNull
    @Override
    public ReservaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Asegúrate de crear el layout res/layout/item_reserva.xml
        View view = LayoutInflater.from(context).inflate(R.layout.item_reserva, parent, false);
        return new ReservaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReservaViewHolder holder, int position) {
        Reserva reserva = reservasList.get(position);

        // Los datos provienen de la consulta JOIN en ReservaDAO.listarReservas()
        holder.tvId.setText("ID: " + reserva.getId());
        holder.tvAmbiente.setText("Ambiente: " + reserva.getNombreAmbiente());
        holder.tvUsuario.setText("Reservado por: " + reserva.getNombreUsuario());
        holder.tvFechas.setText("Inicio: " + reserva.getFechaInicio() + "\nFin: " + reserva.getFechaFin());
        holder.tvMotivo.setText("Motivo: " + (reserva.getMotivo().isEmpty() ? "N/A" : reserva.getMotivo()));
        holder.tvEstado.setText("Estado: " + reserva.getEstadoReserva());

        // Colorear el estado para mejor visibilidad
        switch (reserva.getEstadoReserva()) {
            case ReservasContract.ESTADO_RESERVA_APROBADA:
                holder.tvEstado.setTextColor(Color.parseColor("#006400")); // Verde oscuro
                break;
            case ReservasContract.ESTADO_RESERVA_PENDIENTE:
                holder.tvEstado.setTextColor(Color.parseColor("#FFA500")); // Naranja
                break;
            case ReservasContract.ESTADO_RESERVA_RECHAZADA:
            case ReservasContract.ESTADO_RESERVA_CANCELADA:
                holder.tvEstado.setTextColor(Color.RED);
                break;
            default:
                holder.tvEstado.setTextColor(Color.GRAY);
        }

        // Manejo de clicks para Editar/Seleccionar
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(reserva);
        });
    }

    @Override
    public int getItemCount() {
        return reservasList.size();
    }

    // Método para actualizar la lista de datos
    public void setDatos(List<Reserva> nuevosDatos) {
        reservasList.clear();
        reservasList.addAll(nuevosDatos);
        notifyDataSetChanged();
    }

    public static class ReservaViewHolder extends RecyclerView.ViewHolder {
        final TextView tvId;
        final TextView tvAmbiente;
        final TextView tvUsuario;
        final TextView tvFechas;
        final TextView tvMotivo;
        final TextView tvEstado;

        public ReservaViewHolder(@NonNull View itemView) {
            super(itemView);
            // Asegúrate de que estos IDs existen en item_reserva.xml
            tvId = itemView.findViewById(R.id.tv_reserva_id);
            tvAmbiente = itemView.findViewById(R.id.tv_reserva_ambiente);
            tvUsuario = itemView.findViewById(R.id.tv_reserva_usuario);
            tvFechas = itemView.findViewById(R.id.tv_reserva_fechas);
            tvMotivo = itemView.findViewById(R.id.tv_reserva_motivo);
            tvEstado = itemView.findViewById(R.id.tv_reserva_estado);
        }
    }
}