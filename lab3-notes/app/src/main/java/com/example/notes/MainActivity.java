package com.example.notes;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.notes.ui.CreateNoteFragment;
import com.example.notes.ui.EditNoteFragment;
import com.example.notes.ui.NotesListFragment;
import com.google.android.material.appbar.MaterialToolbar;

/**
 * Single Activity Application: это единственная Activity приложения.
 * Она содержит панель инструментов и контейнер, в который подставляются фрагменты:
 *   NotesListFragment  — список заметок (стартовый экран);
 *   CreateNoteFragment — создание заметки;
 *   EditNoteFragment   — редактирование заметки.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        applySystemBarInsets(findViewById(R.id.appbar), findViewById(R.id.fragment_container));

        FragmentManager fm = getSupportFragmentManager();
        // При повороте экрана FragmentManager сам восстанавливает фрагменты и стек «Назад».
        // Поэтому стартовый фрагмент добавляем только при самом первом запуске.
        if (savedInstanceState == null) {
            fm.beginTransaction()
                    .setReorderingAllowed(true)
                    .add(R.id.fragment_container, new NotesListFragment())
                    .commit();
        }

        // Стрелка «Назад» на панели видна, когда в стеке есть фрагменты (то есть не на списке).
        fm.addOnBackStackChangedListener(this::updateUpButton);
        updateUpButton();
    }

    /** Переход на экран создания заметки. */
    public void openCreateNote() {
        showFragment(new CreateNoteFragment());
    }

    /** Переход на экран редактирования заметки с указанным id. */
    public void openEditNote(long noteId) {
        showFragment(EditNoteFragment.newInstance(noteId));
    }

    /**
     * replace — убрать текущий фрагмент из контейнера и поставить новый;
     * addToBackStack — запомнить транзакцию, чтобы кнопка «Назад» вернула предыдущий экран.
     */
    private void showFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(
                        R.anim.slide_in_right, R.anim.fade_out,   // переход вперёд
                        R.anim.fade_in, R.anim.slide_out_right)   // возврат «Назад»
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    /** Стрелка на панели работает так же, как системная кнопка «Назад». */
    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    private void updateUpButton() {
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            boolean canGoBack = getSupportFragmentManager().getBackStackEntryCount() > 0;
            actionBar.setDisplayHomeAsUpEnabled(canGoBack);
        }
    }

    /**
     * Приложение рисуется «от края до края» (EdgeToEdge). Чтобы панель не залезала под строку
     * состояния, а кнопки и поля — под навигационную панель и клавиатуру, добавляем отступы.
     */
    private void applySystemBarInsets(View appBar, View container) {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            appBar.setPadding(bars.left, bars.top, bars.right, 0);
            container.setPadding(bars.left, 0, bars.right, Math.max(bars.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
