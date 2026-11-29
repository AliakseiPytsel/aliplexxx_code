package com.example.notes.ui;

import android.os.Bundle;

import androidx.annotation.Nullable;

import com.example.notes.R;
import com.example.notes.data.Note;

/** Фрагмент создания новой заметки. */
public class CreateNoteFragment extends NoteFormFragment {

    @Override
    protected int getScreenTitle() {
        return R.string.title_create;
    }

    @Override
    protected boolean showDeleteAction() {
        return false;
    }

    @Override
    protected void onFormReady(@Nullable Bundle savedInstanceState) {
        setInitialValues("", "", "");
        if (savedInstanceState == null) {
            showKeyboard(titleInput); // сразу можно печатать заголовок
        }
    }

    @Override
    protected int onSave(String title, String content, @Nullable Long categoryId) {
        Note note = new Note(title, content);
        note.setCategoryId(categoryId);
        repository.insertNote(note);
        return R.string.note_created;
    }
}
