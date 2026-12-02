package com.example.spacenews;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.spacenews.ui.list.ArticleListFragment;
import com.google.android.material.appbar.MaterialToolbar;

/**
 * Единственная Activity приложения. Сама ничего не показывает: в контейнер fragment_container
 * она кладёт фрагмент со списком, а фрагмент со статьёй открывается поверх него через back stack.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Светлые значки статус-бара поверх тёмной верхней панели
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT));
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        applySystemBarInsets(findViewById(R.id.main), toolbar, findViewById(R.id.fragment_container));

        // При первом запуске добавляем фрагмент со списком. После поворота экрана FragmentManager
        // восстановит фрагменты сам; если добавить ещё раз, на экране окажутся два списка.
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .add(R.id.fragment_container, ArticleListFragment.class, null)
                    .commit();
        }

        // Стрелка «Назад» в верхней панели видна, только когда открыт второй экран
        getSupportFragmentManager().addOnBackStackChangedListener(this::updateUpButton);
        updateUpButton();
    }

    private void updateUpButton() {
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(getSupportFragmentManager().getBackStackEntryCount() > 0);
        }
    }

    /** Нажатие на стрелку в верхней панели — то же, что системная кнопка «Назад». */
    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    /** Отступы, чтобы интерфейс не залезал под статус-бар, панель навигации и вырез камеры. */
    private void applySystemBarInsets(View root, View toolbar, View content) {
        int toolbarHeight = toolbar.getMinimumHeight();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, 0, bars.right, 0);
            // Панель заходит под статус-бар, а заголовок остаётся ниже него
            toolbar.setMinimumHeight(toolbarHeight + bars.top);
            toolbar.setPadding(0, bars.top, 0, 0);
            content.setPadding(0, 0, 0, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
