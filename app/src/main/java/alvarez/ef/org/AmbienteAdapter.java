package alvarez.ef.org;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AmbienteAdapter extends RecyclerView.Adapter<AmbienteAdapter.AmbienteViewHolder> {

    private final List<Ambiente> listaAmbientes;
    private final Context context;
    private OnItemClickListener listener;

    // Interfaz Funcional para manejar el evento de clic de selección (para Editar/Borrar)
    public interface OnItemClickListener {
        void onItemClick(Ambiente ambiente);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public AmbienteAdapter(Context context, List<Ambiente> listaAmbientes) {
        this.context = context;
        this.listaAmbientes = listaAmbientes;
    }

    @NonNull
    @Override
    public AmbienteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Asegúrate de que este layout (item_ambiente.xml) exista en tu carpeta res/layout
        View view = LayoutInflater.from(context).inflate(R.layout.item_ambiente, parent, false);
        return new AmbienteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AmbienteViewHolder holder, int position) {
        final Ambiente ambiente = listaAmbientes.get(position);

        // Se muestran los datos obtenidos por el JOIN en el DAO
        holder.tvId.setText("ID: " + ambiente.getId());
        holder.tvNombre.setText("Nombre: " + ambiente.getNombre());
        // Muestra el nombre del tipo (ej: Aula, Laboratorio)
        holder.tvTipo.setText("Tipo: " + ambiente.getNombreTipoAmbiente());
        holder.tvEstado.setText("Estado: " + ambiente.getEstado());

        // Manejo del click para selección/edición en GestionAmbientesActivity
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(ambiente);
            }
        });
    }

    @Override
    public int getItemCount() {
        return listaAmbientes.size();
    }

    // Método clave para actualizar el RecyclerView desde la Activity
    public void setDatos(List<Ambiente> nuevosDatos) {
        listaAmbientes.clear();
        listaAmbientes.addAll(nuevosDatos);
        notifyDataSetChanged();
    }

    public static class AmbienteViewHolder extends RecyclerView.ViewHolder {
        final TextView tvId, tvNombre, tvTipo, tvEstado;

        public AmbienteViewHolder(@NonNull View itemView) {
            super(itemView);
            // Asegúrate que estos IDs coincidan con tu item_ambiente.xml
            tvId = itemView.findViewById(R.id.tv_ambiente_id);
            tvNombre = itemView.findViewById(R.id.tv_ambiente_nombre);
            tvTipo = itemView.findViewById(R.id.tv_ambiente_tipo);
            tvEstado = itemView.findViewById(R.id.tv_ambiente_estado);
        }
    }
}