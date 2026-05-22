package com.example.daytune.ui.todo;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.daytune.R;
import com.example.daytune.data.database.AppDatabase;
import com.example.daytune.data.entity.TodoEntity;
import com.example.daytune.data.util.DateUtils;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class TodoFragment extends Fragment {

    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private FloatingActionButton fabAdd;

    private TodoAdapter adapter;
    private final List<TodoEntity> items = new ArrayList<>();

    private String dateKey;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_todo, container, false);

        recyclerView = view.findViewById(R.id.todoRecycler);
        tvEmpty = view.findViewById(R.id.todoEmpty);
        fabAdd = view.findViewById(R.id.fabAddTodo);

        dateKey = DateUtils.todayKey();

        adapter = new TodoAdapter(items, new TodoAdapter.Listener() {

            @Override
            public void onToggleDone(final TodoEntity todo, boolean done) {
                todo.done = done;

                final AppDatabase db = AppDatabase.getInstance(requireContext());
                AppDatabase.DB_EXECUTOR.execute(new Runnable() {
                    @Override
                    public void run() {
                        db.todoDao().update(todo);
                        loadTodos();
                    }
                });
            }

            @Override
            public void onDelete(final TodoEntity todo) {
                final AppDatabase db = AppDatabase.getInstance(requireContext());
                AppDatabase.DB_EXECUTOR.execute(new Runnable() {
                    @Override
                    public void run() {
                        db.todoDao().delete(todo);
                        loadTodos();
                    }
                });
            }

            @Override
            public void onEdit(final TodoEntity todo) {
                showEditDialog(todo);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        fabAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddDialog();
            }
        });

        loadTodos();
        return view;
    }

    // ✅ Load todos for the current day
    private void loadTodos() {
        // Fragment might be detached when DB callbacks return
        if (!isAdded()) return;
        final AppDatabase db = AppDatabase.getInstance(requireContext());

        AppDatabase.DB_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {

                final List<TodoEntity> result = db.todoDao().getTodosByDate(dateKey);

                if (!isAdded()) return;
                requireActivity().runOnUiThread(new Runnable() {
                    @Override
                    public void run() {

                        items.clear();
                        items.addAll(result);
                        adapter.notifyDataSetChanged();

                        if (items.isEmpty()) {
                            tvEmpty.setVisibility(View.VISIBLE);
                            recyclerView.setVisibility(View.GONE);
                        } else {
                            tvEmpty.setVisibility(View.GONE);
                            recyclerView.setVisibility(View.VISIBLE);
                        }
                    }
                });
            }
        });
    }

    // ✅ Add dialog
    private void showAddDialog() {
        final EditText input = new EditText(requireContext());
        input.setHint("New task");
        input.setInputType(InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(requireContext())
                .setTitle("Add task")
                .setView(input)
                .setPositiveButton("Add", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {

                        String title = (input.getText() == null) ? "" : input.getText().toString().trim();

                        if (title.isEmpty()) return;
                        if (title.length() > 60) title = title.substring(0, 60);

                        // ✅ Your TodoEntity requires (title, done, date)
                        final TodoEntity todo = new TodoEntity(title, false, dateKey);

                        final AppDatabase db = AppDatabase.getInstance(requireContext());
                        AppDatabase.DB_EXECUTOR.execute(new Runnable() {
                            @Override
                            public void run() {
                                db.todoDao().insert(todo);
                                loadTodos();
                            }
                        });
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ✅ Edit dialog
    private void showEditDialog(@NonNull final TodoEntity todo) {

        final EditText input = new EditText(requireContext());
        input.setHint("Edit task");
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(todo.title);
        input.setSelection(todo.title.length());

        new AlertDialog.Builder(requireContext())
                .setTitle("Edit task")
                .setView(input)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {

                        String newTitle = (input.getText() == null) ? "" : input.getText().toString().trim();

                        if (newTitle.isEmpty()) return;
                        if (newTitle.length() > 60) newTitle = newTitle.substring(0, 60);

                        todo.title = newTitle;

                        final AppDatabase db = AppDatabase.getInstance(requireContext());
                        AppDatabase.DB_EXECUTOR.execute(new Runnable() {
                            @Override
                            public void run() {
                                db.todoDao().update(todo);
                                loadTodos();
                            }
                        });
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
