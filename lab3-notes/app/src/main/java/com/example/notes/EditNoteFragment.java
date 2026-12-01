package com.example.notes;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import java.util.Arrays;
import java.util.List;

/** Экран редактирования и удаления заметки. id заметки приходит через аргументы фрагмента. */
public class EditNoteFragment extends Fragment {

    private static final String ARG_ID = "note_id";

    private DatabaseHelper db;
    private Note note;
    private EditText titleEdit;
    private EditText contentEdit;
    private Spinner categorySpinner;

    /** Создание фрагмента с передачей id через Bundle (переживает поворот экрана). */
    public static EditNoteFragment newInstance(long noteId) {
        Bundle args = new Bundle();
        args.putLong(ARG_ID, noteId);
        EditNoteFragment fragment = new EditNoteFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_note, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        requireActivity().setTitle(R.string.title_edit);

        titleEdit = view.findViewById(R.id.title_edit);
        contentEdit = view.findViewById(R.id.content_edit);
        categorySpinner = view.findViewById(R.id.category_spinner);
        Button saveButton = view.findViewById(R.id.save_button);
        Button deleteButton = view.findViewById(R.id.delete_button);

        db = new DatabaseHelper(requireContext());
        note = db.getNote(requireArguments().getLong(ARG_ID));
        if (note == null) {
            getParentFragmentManager().popBackStack();
            return;
        }

        // Заполняем поля только при первом открытии: после поворота экрана Android
        // сам восстановит введённый текст, и мы не должны его затереть.
        if (savedInstanceState == null) {
            titleEdit.setText(note.title);
            contentEdit.setText(note.content);
            List<String> categories = Arrays.asList(getResources().getStringArray(R.array.categories));
            int index = categories.indexOf(note.category);
            categorySpinner.setSelection(Math.max(index, 0));
        }

        saveButton.setOnClickListener(v -> save());
        deleteButton.setOnClickListener(v -> confirmDelete());
    }

    private void save() {
        String title = titleEdit.getText().toString().trim();
        if (title.isEmpty()) {
            titleEdit.setError(getString(R.string.error_title));
            return;
        }
        note.title = title;
        note.content = contentEdit.getText().toString().trim();
        note.category = categorySpinner.getSelectedItem().toString();

        db.updateNote(note);
        getParentFragmentManager().popBackStack();
    }

    /** Удаление с подтверждением. */
    private void confirmDelete() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.delete_question)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    db.deleteNote(note.id);
                    getParentFragmentManager().popBackStack();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
