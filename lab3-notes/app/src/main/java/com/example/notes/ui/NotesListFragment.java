package com.example.notes.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.notes.MainActivity;
import com.example.notes.R;
import com.example.notes.data.Category;
import com.example.notes.data.Note;
import com.example.notes.data.NoteUtils;
import com.example.notes.data.NotesRepository;
import com.example.notes.data.SortOrder;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Фрагмент со списком всех заметок (RecyclerView) и кнопкой «+» для создания новой.
 * Дополнительно: поиск, сортировка, фильтр и группировка по категориям,
 * перетаскивание (drag&drop) и удаление свайпом с возможностью отмены.
 */
public class NotesListFragment extends Fragment implements NotesAdapter.Listener {

    private static final String PREFS_NAME = "notes_prefs";
    private static final String PREF_SORT = "sort_order";
    private static final String PREF_GROUPED = "grouped";
    private static final String STATE_QUERY = "query";
    private static final String STATE_FILTER = "category_filter";

    private NotesRepository repository;
    private SharedPreferences prefs;

    // Состояние экрана. Поля фрагмента живут, пока фрагмент лежит в стеке «Назад»,
    // а при повороте экрана сохраняются в onSaveInstanceState.
    private SortOrder sortOrder;
    private boolean grouped;
    private String query = "";
    private long categoryFilter = NotesRepository.FILTER_ALL;

    // View — существуют только между onViewCreated и onDestroyView.
    private RecyclerView recyclerView;
    private TextView emptyView;
    private ChipGroup chipGroup;
    private NotesAdapter adapter;
    private ItemTouchHelper itemTouchHelper;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = new NotesRepository(requireContext());
        prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        sortOrder = SortOrder.fromName(prefs.getString(PREF_SORT, null));
        grouped = prefs.getBoolean(PREF_GROUPED, false);
        if (savedInstanceState != null) {
            query = savedInstanceState.getString(STATE_QUERY, "");
            categoryFilter = savedInstanceState.getLong(STATE_FILTER, NotesRepository.FILTER_ALL);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notes_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        requireActivity().setTitle(R.string.app_name);

        recyclerView = view.findViewById(R.id.notes_recycler);
        emptyView = view.findViewById(R.id.empty_view);
        chipGroup = view.findViewById(R.id.category_chips);
        EditText searchInput = view.findViewById(R.id.search_input);
        FloatingActionButton fab = view.findViewById(R.id.fab_add);

        // RecyclerView = LayoutManager (как располагать) + Adapter (что показывать).
        adapter = new NotesAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        itemTouchHelper = new ItemTouchHelper(new TouchCallback());
        itemTouchHelper.attachToRecyclerView(recyclerView);

        fab.setOnClickListener(v -> ((MainActivity) requireActivity()).openCreateNote());

        // Поиск «на лету»: список обновляется после каждого введённого символа.
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                String newQuery = s.toString();
                if (!newQuery.equals(query)) {
                    query = newQuery;
                    loadNotes();
                }
            }
        });

        // Меню на панели инструментов. Привязано к жизненному циклу View фрагмента:
        // когда открывается другой экран, пункты этого меню исчезают автоматически.
        requireActivity().addMenuProvider(new ListMenuProvider(), getViewLifecycleOwner(),
                Lifecycle.State.RESUMED);

        refresh();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_QUERY, query);
        outState.putLong(STATE_FILTER, categoryFilter);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        recyclerView = null;
        emptyView = null;
        chipGroup = null;
        adapter = null;
        itemTouchHelper = null;
    }

    // =====================================================================
    // Загрузка данных
    // =====================================================================

    /** Полное обновление экрана: чипы категорий + список. */
    private void refresh() {
        rebuildCategoryChips();
        loadNotes();
    }

    /** Читает заметки из базы с учётом поиска, фильтра и сортировки и отдаёт их адаптеру. */
    private void loadNotes() {
        if (adapter == null) {
            return; // View уже уничтожено (например, пришёл поздний колбэк)
        }
        List<Note> notes = repository.getNotes(query, categoryFilter, sortOrder);
        int noCategoryColor = ContextCompat.getColor(requireContext(), R.color.no_category);
        adapter.submitList(ListItemsBuilder.build(notes, grouped,
                getString(R.string.no_category), noCategoryColor));
        adapter.setDragEnabled(isDragAllowed());

        boolean filtered = !query.trim().isEmpty() || categoryFilter != NotesRepository.FILTER_ALL;
        emptyView.setText(filtered ? R.string.empty_search : R.string.empty_notes);
        emptyView.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** Чипы над списком: «Все», категории, «Без категории». Нажатие — фильтр по категории. */
    private void rebuildCategoryChips() {
        List<Category> categories = repository.getCategories();

        boolean filterExists = categoryFilter == NotesRepository.FILTER_ALL
                || categoryFilter == NotesRepository.FILTER_NO_CATEGORY;
        for (Category category : categories) {
            if (category.getId() == categoryFilter) {
                filterExists = true;
                break;
            }
        }
        if (!filterExists) {
            categoryFilter = NotesRepository.FILTER_ALL; // выбранную категорию удалили
        }

        chipGroup.setOnCheckedStateChangeListener(null);
        chipGroup.removeAllViews();
        addChip(getString(R.string.filter_all), NotesRepository.FILTER_ALL, null);
        for (Category category : categories) {
            addChip(category.getName(), category.getId(), category.getColor());
        }
        addChip(getString(R.string.no_category), NotesRepository.FILTER_NO_CATEGORY, null);

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            Chip chip = group.findViewById(checkedIds.get(0));
            categoryFilter = (Long) chip.getTag();
            loadNotes();
        });
    }

    private void addChip(String text, long filter, @Nullable Integer color) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter, chipGroup, false);
        chip.setId(View.generateViewId());
        chip.setText(text);
        chip.setTag(filter);
        if (color != null) {
            chip.setChipIconResource(R.drawable.ic_circle);
            chip.setChipIconTint(ColorStateList.valueOf(color));
            chip.setChipIconVisible(true);
        }
        chipGroup.addView(chip);
        if (filter == categoryFilter) {
            chip.setChecked(true);
        }
    }

    /** Перетаскивать заметки можно только в режиме ручной сортировки. */
    private boolean isDragAllowed() {
        return sortOrder == SortOrder.MANUAL;
    }

    // =====================================================================
    // NotesAdapter.Listener
    // =====================================================================

    @Override
    public void onNoteClick(Note note) {
        ((MainActivity) requireActivity()).openEditNote(note.getId());
    }

    @Override
    public void onStartDrag(RecyclerView.ViewHolder holder) {
        if (itemTouchHelper != null && isDragAllowed()) {
            itemTouchHelper.startDrag(holder);
        }
    }

    // =====================================================================
    // Удаление
    // =====================================================================

    /** Удаление свайпом: заметка удаляется сразу, но её можно вернуть кнопкой «Отменить». */
    private void deleteWithUndo(Note note) {
        repository.deleteNote(note.getId());
        refresh();
        Snackbar.make(requireView(), getString(R.string.note_deleted, note.getTitle()),
                        Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> {
                    repository.restoreNote(note);
                    if (getView() != null) {
                        refresh();
                    }
                })
                .show();
    }

    private void confirmDeleteAll() {
        if (repository.getNotes("", NotesRepository.FILTER_ALL, sortOrder).isEmpty()) {
            Toast.makeText(requireContext(), R.string.nothing_to_delete, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_all_title)
                .setMessage(R.string.delete_all_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    int count = repository.deleteAllNotes();
                    refresh();
                    Snackbar.make(requireView(), getString(R.string.deleted_count, count),
                            Snackbar.LENGTH_SHORT).show();
                })
                .show();
    }

    // =====================================================================
    // Категории
    // =====================================================================

    /** Диалог со списком категорий: нажатие на категорию — удалить её, кнопка — добавить новую. */
    private void showCategoriesDialog() {
        List<Category> categories = repository.getCategories();
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.categories)
                .setPositiveButton(R.string.add_category, (d, w) -> showAddCategoryDialog())
                .setNegativeButton(R.string.close, null);

        if (categories.isEmpty()) {
            builder.setMessage(R.string.no_categories);
        } else {
            String[] labels = new String[categories.size()];
            for (int i = 0; i < categories.size(); i++) {
                Category c = categories.get(i);
                labels[i] = getString(R.string.category_with_count, c.getName(), c.getNoteCount());
            }
            builder.setItems(labels, (d, which) -> confirmDeleteCategory(categories.get(which)));
        }
        builder.show();
    }

    private void showAddCategoryDialog() {
        EditText input = new EditText(requireContext());
        input.setHint(R.string.category_name_hint);
        input.setSingleLine(true);
        FrameLayout frame = new FrameLayout(requireContext());
        int padding = getResources().getDimensionPixelSize(R.dimen.dialog_padding);
        frame.setPadding(padding, padding / 2, padding, 0);
        frame.addView(input);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.add_category)
                .setView(frame)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.add, (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(requireContext(), R.string.category_name_empty,
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    repository.findOrCreateCategory(name);
                    refresh();
                })
                .show();
    }

    private void confirmDeleteCategory(Category category) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.delete_category_title, category.getName()))
                .setMessage(R.string.delete_category_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    repository.deleteCategory(category.getId());
                    refresh();
                })
                .show();
    }

    // =====================================================================
    // Меню: сортировка, группировка, категории, удалить всё
    // =====================================================================

    private class ListMenuProvider implements MenuProvider {

        @Override
        public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
            menuInflater.inflate(R.menu.menu_notes_list, menu);
        }

        @Override
        public void onPrepareMenu(@NonNull Menu menu) {
            MenuItem sortItem = menu.findItem(sortMenuId(sortOrder));
            if (sortItem != null) {
                sortItem.setChecked(true);
            }
            menu.findItem(R.id.action_group).setChecked(grouped);
        }

        @Override
        public boolean onMenuItemSelected(@NonNull MenuItem item) {
            int id = item.getItemId();
            SortOrder newOrder = sortOrderForMenuId(id);
            if (newOrder != null) {
                sortOrder = newOrder;
                prefs.edit().putString(PREF_SORT, newOrder.name()).apply();
                item.setChecked(true);
                loadNotes();
                if (newOrder == SortOrder.MANUAL) {
                    Toast.makeText(requireContext(), R.string.drag_hint, Toast.LENGTH_SHORT).show();
                }
                return true;
            }
            if (id == R.id.action_group) {
                grouped = !grouped;
                prefs.edit().putBoolean(PREF_GROUPED, grouped).apply();
                item.setChecked(grouped);
                loadNotes();
                return true;
            }
            if (id == R.id.action_categories) {
                showCategoriesDialog();
                return true;
            }
            if (id == R.id.action_delete_all) {
                confirmDeleteAll();
                return true;
            }
            return false; // R.id.action_sort — просто открывает подменю
        }
    }

    private static int sortMenuId(SortOrder order) {
        switch (order) {
            case MANUAL: return R.id.sort_manual;
            case UPDATED_ASC: return R.id.sort_updated_asc;
            case CREATED_DESC: return R.id.sort_created_desc;
            case TITLE_ASC: return R.id.sort_title_asc;
            case TITLE_DESC: return R.id.sort_title_desc;
            case UPDATED_DESC:
            default: return R.id.sort_updated_desc;
        }
    }

    @Nullable
    private static SortOrder sortOrderForMenuId(int id) {
        if (id == R.id.sort_manual) return SortOrder.MANUAL;
        if (id == R.id.sort_updated_desc) return SortOrder.UPDATED_DESC;
        if (id == R.id.sort_updated_asc) return SortOrder.UPDATED_ASC;
        if (id == R.id.sort_created_desc) return SortOrder.CREATED_DESC;
        if (id == R.id.sort_title_asc) return SortOrder.TITLE_ASC;
        if (id == R.id.sort_title_desc) return SortOrder.TITLE_DESC;
        return null;
    }

    // =====================================================================
    // Drag&drop и свайп (ItemTouchHelper)
    // =====================================================================

    private class TouchCallback extends ItemTouchHelper.Callback {

        private boolean orderChanged;

        /** Какие жесты разрешены для элемента: заголовки не двигаются и не удаляются. */
        @Override
        public int getMovementFlags(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
            int position = vh.getBindingAdapterPosition();
            if (position == RecyclerView.NO_POSITION || adapter.getItem(position).isHeader()) {
                return 0;
            }
            int dragFlags = isDragAllowed() ? ItemTouchHelper.UP | ItemTouchHelper.DOWN : 0;
            int swipeFlags = ItemTouchHelper.START | ItemTouchHelper.END;
            return makeMovementFlags(dragFlags, swipeFlags);
        }

        /** Долгое нажатие на карточку тоже начинает перетаскивание. */
        @Override
        public boolean isLongPressDragEnabled() {
            return isDragAllowed();
        }

        /** Нельзя бросить заметку на заголовок или (при группировке) в чужую категорию. */
        @Override
        public boolean canDropOver(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder current,
                                   @NonNull RecyclerView.ViewHolder target) {
            int targetPos = target.getBindingAdapterPosition();
            int currentPos = current.getBindingAdapterPosition();
            if (targetPos == RecyclerView.NO_POSITION || currentPos == RecyclerView.NO_POSITION) {
                return false;
            }
            ListItem targetItem = adapter.getItem(targetPos);
            if (targetItem.isHeader()) {
                return false;
            }
            return !grouped || Objects.equals(targetItem.getCategoryId(),
                    adapter.getItem(currentPos).getCategoryId());
        }

        @Override
        public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                              @NonNull RecyclerView.ViewHolder target) {
            adapter.moveItem(vh.getBindingAdapterPosition(), target.getBindingAdapterPosition());
            orderChanged = true;
            return true;
        }

        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
            int position = vh.getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION) {
                deleteWithUndo(adapter.getItem(position).getNote());
            }
        }

        /** Поднятая карточка чуть прозрачнее, чтобы было видно, что её перетаскивают. */
        @Override
        public void onSelectedChanged(@Nullable RecyclerView.ViewHolder vh, int actionState) {
            super.onSelectedChanged(vh, actionState);
            if (vh != null && actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
                vh.itemView.setAlpha(0.85f);
            }
        }

        /** Палец отпущен: сохраняем новый порядок в базу. */
        @Override
        public void clearView(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
            super.clearView(rv, vh);
            vh.itemView.setAlpha(1f);
            if (orderChanged) {
                orderChanged = false;
                saveOrder();
            }
        }

        @Override
        public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv,
                                @NonNull RecyclerView.ViewHolder vh, float dX, float dY,
                                int actionState, boolean isCurrentlyActive) {
            // При свайпе карточка постепенно бледнеет.
            if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                float width = vh.itemView.getWidth();
                vh.itemView.setAlpha(1f - Math.min(1f, Math.abs(dX) / width));
            }
            super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive);
        }
    }

    /**
     * Сохраняет порядок после перетаскивания. При группировке позиции пересчитываются
     * внутри каждой категории отдельно, чтобы не перемешать порядок в общем списке.
     */
    private void saveOrder() {
        List<Note> ordered = adapter.getNotesInOrder();
        List<Note> changed = new ArrayList<>();
        if (grouped) {
            Map<Long, List<Note>> byCategory = new LinkedHashMap<>();
            for (Note note : ordered) {
                byCategory.computeIfAbsent(note.getCategoryId(), k -> new ArrayList<>()).add(note);
            }
            for (List<Note> group : byCategory.values()) {
                changed.addAll(NoteUtils.reassignPositions(group));
            }
        } else {
            changed.addAll(NoteUtils.reassignPositions(ordered));
        }
        repository.updatePositions(changed);
    }
}
