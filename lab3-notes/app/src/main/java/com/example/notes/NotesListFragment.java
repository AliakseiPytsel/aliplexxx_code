package com.example.notes;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Экран со списком заметок: поиск, сортировка, группировка, перетаскивание и кнопка «+». */
public class NotesListFragment extends Fragment {

    private DatabaseHelper db;
    private NotesAdapter adapter;
    private EditText searchEdit;
    private Spinner sortSpinner;
    private CheckBox groupCheck;
    private TextView emptyText;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notes_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        requireActivity().setTitle(R.string.app_name);
        db = new DatabaseHelper(requireContext());

        searchEdit = view.findViewById(R.id.search_edit);
        sortSpinner = view.findViewById(R.id.sort_spinner);
        groupCheck = view.findViewById(R.id.group_check);
        emptyText = view.findViewById(R.id.empty_text);
        RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
        FloatingActionButton addButton = view.findViewById(R.id.add_button);

        // Список: LayoutManager расставляет элементы, адаптер их заполняет
        adapter = new NotesAdapter(note -> ((MainActivity) requireActivity()).openEditNote(note.id));
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        // Кнопка «+» — переход на экран создания
        addButton.setOnClickListener(v -> ((MainActivity) requireActivity()).openAddNote());

        // Поиск: список обновляется после каждой введённой буквы
        searchEdit.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int count) { }
            public void afterTextChanged(Editable s) {
                loadNotes();
            }
        });

        // Сортировка
        sortSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                loadNotes();
            }
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        // Группировка по категориям
        groupCheck.setOnCheckedChangeListener((button, checked) -> loadNotes());

        // Drag&drop: удерживаем заметку и тянем вверх/вниз
        ItemTouchHelper touchHelper = new ItemTouchHelper(
                new ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
                    @Override
                    public boolean isLongPressDragEnabled() {
                        return canDrag();
                    }

                    @Override
                    public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder from,
                                          @NonNull RecyclerView.ViewHolder to) {
                        adapter.moveNote(from.getBindingAdapterPosition(), to.getBindingAdapterPosition());
                        return true;
                    }

                    @Override
                    public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                        // свайп не используется
                    }

                    // Палец отпущен — сохраняем новый порядок в базу
                    @Override
                    public void clearView(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
                        super.clearView(rv, vh);
                        db.savePositions(adapter.getNotes());
                    }
                });
        touchHelper.attachToRecyclerView(recyclerView);

        loadNotes();
    }

    /** Выбранная сортировка (порядок пунктов как в массиве sort_options в strings.xml). */
    private String getSort() {
        switch (sortSpinner.getSelectedItemPosition()) {
            case 1:
                return DatabaseHelper.SORT_TITLE;
            case 2:
                return DatabaseHelper.SORT_MANUAL;
            default:
                return DatabaseHelper.SORT_DATE;
        }
    }

    /** Перетаскивать можно только при ручной сортировке, без группировки и без поиска. */
    private boolean canDrag() {
        return getSort().equals(DatabaseHelper.SORT_MANUAL)
                && !groupCheck.isChecked()
                && searchEdit.getText().toString().trim().isEmpty();
    }

    /** Загружает заметки из базы, применяет поиск и показывает в списке. */
    private void loadNotes() {
        boolean grouped = groupCheck.isChecked();
        List<Note> allNotes = db.getNotes(getSort(), grouped);

        // Поиск по заголовку и тексту без учёта регистра
        String query = searchEdit.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Note> result = new ArrayList<>();
        for (Note note : allNotes) {
            String text = (note.title + " " + note.content).toLowerCase(Locale.ROOT);
            if (text.contains(query)) {
                result.add(note);
            }
        }

        adapter.setNotes(result, grouped);
        emptyText.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
