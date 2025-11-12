package alvarez.ef.org;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

// === MEJORA: Adapter con setDatos para refrescar la lista automáticamente ===
public class UsuarioAdapter extends RecyclerView.Adapter<UsuarioAdapter.UsuarioViewHolder> {

    private final Context context;
    private final List<Usuario> listaUsuarios = new ArrayList<>();
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Usuario usuario);
    }
    public void setOnItemClickListener(OnItemClickListener l) { this.listener = l; }

    public UsuarioAdapter(Context context) { this.context = context; }

    public void setDatos(List<Usuario> nuevos) {
        listaUsuarios.clear();
        if (nuevos != null) listaUsuarios.addAll(nuevos);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public UsuarioViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_usuario, parent, false);
        return new UsuarioViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UsuarioViewHolder holder, int position) {
        Usuario u = listaUsuarios.get(position);
        holder.tvNombreCompleto.setText(u.getNombre() + " " + u.getApellido());
        holder.tvEmail.setText("Email: " + u.getEmail());
        holder.tvRol.setText("Rol: " + u.getNombreRol());
        holder.tvId.setText("ID: " + u.getId());
        holder.tvContrasena.setText("Contraseña: ********"); // seguridad visual
        holder.itemView.setOnClickListener(v -> { if (listener != null) listener.onItemClick(u); });
    }

    @Override public int getItemCount() { return listaUsuarios.size(); }

    static class UsuarioViewHolder extends RecyclerView.ViewHolder {
        final TextView tvId, tvNombreCompleto, tvEmail, tvRol, tvContrasena;
        UsuarioViewHolder(@NonNull View itemView) {
            super(itemView);
            tvId = itemView.findViewById(R.id.tv_usuario_id);
            tvNombreCompleto = itemView.findViewById(R.id.tv_usuario_nombre_completo);
            tvEmail = itemView.findViewById(R.id.tv_usuario_email);
            tvRol = itemView.findViewById(R.id.tv_usuario_rol);
            tvContrasena = itemView.findViewById(R.id.tv_usuario_contrasena);
        }
    }
}
