package com.example.notes.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.example.notes.R;
import com.example.notes.data.Note;

import java.text.DateFormat;
import java.util.Date;

/**
 * Фрагмент редактирования существующей заметки.
 * id заметки передаётся через аргументы (Bundle) — они переживают пересоздание фрагмента.
 */
public class EditNoteFragment extends NoteFormFragment {

    private static final String ARG_NOTE_ID = "note_id";

    private Note note;

    /** Фабричный метод: у фрагмента должен быть пустой конструктор, параметры — только через аргументы. */
    public static EditNoteFragment newInstance(long noteId) {
        Bundle args = new Bundle();
        args.putLong(ARG_NOTE_ID, noteId);
        EditNoteFragment fragment = new EditNoteFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    protected int getScreenTitle() {
        return R.string.title_edit;
    }

    @Override
    protected boolean showDeleteAction() {
        return true;
    }

    @Override
    protected void onFormReady(@Nullable Bundle savedInstanceState) {
        // Заметку читаем из базы каждый раз, когда создаётся View (и после поворота экрана).
        note = repository.getNote(requireArguments().getLong(ARG_NOTE_ID));
        if (note == null) {
            // Заметку успели удалить — показывать нечего.
            Toast.makeText(requireContext(), R.string.note_not_found, Toast.LENGTH_SHORT).show();
            getParentFragmentManager().popBackStack();
            return;
        }
        String category = note.hasCategory() ? note.getCategoryName() : "";
        setInitialValues(note.getTitle(), note.getContent(), category);
        // После поворота экрана поля уже восстановлены системой — не затираем правки пользователя.
        if (savedInstanceState == null) {
            fillForm(note.getTitle(), note.getContent(), category);
        }

        DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        infoText.setText(getString(R.string.note_info,
                format.format(new Date(note.getCreatedAt())),
                format.format(new Date(note.getUpdatedAt()))));
        infoText.setVisibility(View.VISIBLE);
    }

    @Override
    protected int onSave(String title, String content, @Nullable Long categoryId) {
        note.setTitle(title);
        note.setContent(content);
        note.setCategoryId(categoryId);
        repository.updateNote(note);
        return R.string.note_updated;
    }

    @Override
    protected void onDelete() {
        repository.deleteNote(note.getId());
        Toast.makeText(requireContext(), R.string.note_removed, Toast.LENGTH_SHORT).show();
        close();
    }
}
