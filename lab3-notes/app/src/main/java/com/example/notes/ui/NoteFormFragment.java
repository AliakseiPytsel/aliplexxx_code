package com.example.notes.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.MenuProvider;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;

import com.example.notes.R;
import com.example.notes.data.Category;
import com.example.notes.data.NotesRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Общая основа экранов создания и редактирования: одна и та же форма
 * (заголовок, категория, текст), кнопка «Сохранить» и вопрос о несохранённых изменениях.
 * Конкретные действия задают наследники: CreateNoteFragment и EditNoteFragment.
 */
public abstract class NoteFormFragment extends Fragment {

    protected NotesRepository repository;

    protected TextInputLayout titleLayout;
    protected TextInputEditText titleInput;
    protected TextInputEditText contentInput;
    protected MaterialAutoCompleteTextView categoryInput;
    protected TextView infoText;

    // Значения полей на момент открытия экрана — чтобы понять, менял ли пользователь что-то.
    private String initialTitle = "";
    private String initialContent = "";
    private String initialCategory = "";

    /** Заголовок экрана на панели инструментов. */
    @StringRes
    protected abstract int getScreenTitle();

    /** Показывать ли кнопку «Удалить» (только при редактировании). */
    protected abstract boolean showDeleteAction();

    /** Заполнение формы. savedInstanceState != null — после поворота, поля уже восстановлены. */
    protected abstract void onFormReady(@Nullable Bundle savedInstanceState);

    /** Сохранение в базу. Возвращает id текста-сообщения для Toast. */
    @StringRes
    protected abstract int onSave(String title, String content, @Nullable Long categoryId);

    /** Удаление (нажата кнопка «Удалить» и подтверждено). */
    protected void onDelete() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_note_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        requireActivity().setTitle(getScreenTitle());
        repository = new NotesRepository(requireContext());

        titleLayout = view.findViewById(R.id.title_layout);
        titleInput = view.findViewById(R.id.title_input);
        contentInput = view.findViewById(R.id.content_input);
        categoryInput = view.findViewById(R.id.category_input);
        infoText = view.findViewById(R.id.note_info);

        // Выпадающий список существующих категорий; можно и вписать новую.
        List<String> names = new ArrayList<>();
        for (Category category : repository.getCategories()) {
            names.add(category.getName());
        }
        ArrayAdapter<String> categoryAdapter =
                new ArrayAdapter<>(requireContext(), R.layout.item_dropdown, names);
        categoryInput.setAdapter(categoryAdapter);

        // Ошибка «Введите заголовок» пропадает, как только пользователь начинает печатать.
        titleInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                titleLayout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        onFormReady(savedInstanceState);

        requireActivity().addMenuProvider(new FormMenuProvider(), getViewLifecycleOwner(),
                Lifecycle.State.RESUMED);

        // Кнопка «Назад»: если есть несохранённые изменения — спросить пользователя.
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (hasUnsavedChanges()) {
                            showDiscardDialog();
                        } else {
                            close();
                        }
                    }
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        titleLayout = null;
        titleInput = null;
        contentInput = null;
        categoryInput = null;
        infoText = null;
    }

    /** Запомнить исходные значения полей (вызывают наследники после заполнения формы). */
    protected void setInitialValues(String title, String content, String category) {
        initialTitle = title == null ? "" : title;
        initialContent = content == null ? "" : content;
        initialCategory = category == null ? "" : category;
    }

    /** Заполнить поля формы. setText(..., false) у списка — чтобы не выскакивал выпадающий список. */
    protected void fillForm(String title, String content, String category) {
        titleInput.setText(title);
        contentInput.setText(content);
        categoryInput.setText(category == null ? "" : category, false);
    }

    private String text(TextView view) {
        return view.getText() == null ? "" : view.getText().toString();
    }

    private boolean hasUnsavedChanges() {
        return !text(titleInput).equals(initialTitle)
                || !text(contentInput).equals(initialContent)
                || !text(categoryInput).trim().equals(initialCategory);
    }

    /** Проверка и сохранение. Заголовок обязателен. */
    private void save() {
        String title = text(titleInput).trim();
        String content = text(contentInput).trim();
        if (title.isEmpty()) {
            titleLayout.setError(getString(R.string.error_empty_title));
            titleInput.requestFocus();
            return;
        }
        Long categoryId = repository.findOrCreateCategory(text(categoryInput));
        int message = onSave(title, content, categoryId);
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        close();
    }

    private void showDiscardDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.unsaved_title)
                .setMessage(R.string.unsaved_message)
                .setPositiveButton(R.string.save, (d, w) -> save())
                .setNegativeButton(R.string.discard, (d, w) -> close())
                .setNeutralButton(R.string.cancel, null)
                .show();
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_note_title)
                .setMessage(R.string.delete_note_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> onDelete())
                .show();
    }

    /** Закрыть экран: спрятать клавиатуру и вернуться к списку (снять фрагмент со стека). */
    protected void close() {
        View view = getView();
        if (view != null) {
            WindowCompat.getInsetsController(requireActivity().getWindow(), view)
                    .hide(WindowInsetsCompat.Type.ime());
        }
        getParentFragmentManager().popBackStack();
    }

    /** Показать клавиатуру для поля (используется на экране создания). */
    protected void showKeyboard(View field) {
        field.requestFocus();
        // post — дождаться, пока поле появится на экране, иначе запрос клавиатуры игнорируется.
        field.post(() -> {
            if (isAdded()) {
                WindowCompat.getInsetsController(requireActivity().getWindow(), field)
                        .show(WindowInsetsCompat.Type.ime());
            }
        });
    }

    private class FormMenuProvider implements MenuProvider {
        @Override
        public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
            menuInflater.inflate(R.menu.menu_note_form, menu);
            menu.findItem(R.id.action_delete).setVisible(showDeleteAction());
        }

        @Override
        public boolean onMenuItemSelected(@NonNull MenuItem item) {
            if (item.getItemId() == R.id.action_save) {
                save();
                return true;
            }
            if (item.getItemId() == R.id.action_delete) {
                confirmDelete();
                return true;
            }
            return false;
        }
    }
}
