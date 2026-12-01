package com.example.notes;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

/** Экран создания новой заметки. */
public class AddNoteFragment extends Fragment {

    private EditText titleEdit;
    private EditText contentEdit;
    private Spinner categorySpinner;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_note, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        requireActivity().setTitle(R.string.title_add);

        titleEdit = view.findViewById(R.id.title_edit);
        contentEdit = view.findViewById(R.id.content_edit);
        categorySpinner = view.findViewById(R.id.category_spinner);
        Button saveButton = view.findViewById(R.id.save_button);
        Button deleteButton = view.findViewById(R.id.delete_button);

        deleteButton.setVisibility(View.GONE); // удалять ещё нечего
        saveButton.setOnClickListener(v -> save());
    }

    private void save() {
        String title = titleEdit.getText().toString().trim();
        if (title.isEmpty()) {
            titleEdit.setError(getString(R.string.error_title));
            return;
        }
        Note note = new Note();
        note.title = title;
        note.content = contentEdit.getText().toString().trim();
        note.category = categorySpinner.getSelectedItem().toString();

        new DatabaseHelper(requireContext()).addNote(note);
        getParentFragmentManager().popBackStack(); // назад к списку
    }
}
