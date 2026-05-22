package com.example.daytune.ui.todo;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.daytune.R;
import com.example.daytune.data.entity.TodoEntity;

import java.util.List;

public class TodoAdapter extends RecyclerView.Adapter<TodoAdapter.VH> {

    public interface Listener {
        void onToggleDone(TodoEntity todo, boolean done);
        void onDelete(TodoEntity todo);
        void onEdit(TodoEntity todo);
    }


    private final List<TodoEntity> items;
    private final Listener listener;

    public TodoAdapter(List<TodoEntity> items, Listener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_todo, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        TodoEntity item = items.get(position);

        h.title.setText(item.title);

        h.checkBox.setOnCheckedChangeListener(null);
        h.checkBox.setChecked(item.done);

        if (item.done) {
            h.title.setPaintFlags(h.title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            h.title.setAlpha(0.6f);
        } else {
            h.title.setPaintFlags(h.title.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            h.title.setAlpha(1f);
        }

        h.checkBox.setOnCheckedChangeListener((buttonView, isChecked) ->
                listener.onToggleDone(item, isChecked)
        );

        h.btnDelete.setOnClickListener(v -> listener.onDelete(item));
        h.itemView.setOnClickListener(v -> listener.onEdit(item));


        // Optional: long-press anywhere to delete
        h.itemView.setOnLongClickListener(v -> {
            listener.onDelete(item);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        CheckBox checkBox;
        TextView title;
        ImageButton btnDelete;

        VH(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.todoCheck);
            title = itemView.findViewById(R.id.todoTitle);
            btnDelete = itemView.findViewById(R.id.todoDelete);
        }
    }
}
