package com.example.notes;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

/**
 * Единственная Activity приложения (Single Activity).
 * В контейнер R.id.container по очереди подставляются фрагменты-экраны.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // При повороте экрана фрагмент восстанавливается сам, поэтому добавляем его только при первом запуске
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .add(R.id.container, new NotesListFragment())
                    .commit();
        }
    }

    /** Открыть экран создания заметки. */
    public void openAddNote() {
        openFragment(new AddNoteFragment());
    }

    /** Открыть экран редактирования заметки. */
    public void openEditNote(long noteId) {
        openFragment(EditNoteFragment.newInstance(noteId));
    }

    /** replace — заменить текущий экран, addToBackStack — чтобы кнопка «Назад» вернула список. */
    private void openFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.container, fragment)
                .addToBackStack(null)
                .commit();
    }
}
