package com.example.notes.ui;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.example.notes.R;
import com.example.notes.data.Note;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Адаптер связывает данные (список ListItem) с RecyclerView:
 *  - onCreateViewHolder создаёт View элемента из XML (через LayoutInflater) и оборачивает в ViewHolder;
 *  - onBindViewHolder заполняет готовый ViewHolder данными конкретной позиции;
 *  - getItemCount сообщает, сколько всего элементов;
 *  - getItemViewType различает заголовки групп и заметки.
 */
public class NotesAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    /** Обратные вызовы во фрагмент: адаптер сам ничего не знает о навигации и базе. */
    public interface Listener {
        void onNoteClick(Note note);

        void onStartDrag(RecyclerView.ViewHolder holder);
    }

    private final Listener listener;
    private final DateFormat dateFormat =
            new SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.getDefault());
    private List<ListItem> items = new ArrayList<>();
    private boolean dragEnabled;

    public NotesAdapter(Listener listener) {
        this.listener = listener;
    }

    /**
     * Новый список. DiffUtil сравнивает старый и новый списки и вызывает точечные
     * notifyItemInserted/Removed/Moved/Changed — поэтому изменения анимируются.
     */
    public void submitList(List<ListItem> newItems) {
        List<ListItem> oldItems = items;
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return oldItems.size();
            }

            @Override
            public int getNewListSize() {
                return newItems.size();
            }

            @Override
            public boolean areItemsTheSame(int oldPos, int newPos) {
                return oldItems.get(oldPos).getKey().equals(newItems.get(newPos).getKey());
            }

            @Override
            public boolean areContentsTheSame(int oldPos, int newPos) {
                return sameContent(oldItems.get(oldPos), newItems.get(newPos));
            }
        });
        items = new ArrayList<>(newItems);
        diff.dispatchUpdatesTo(this);
    }

    /** Включает/выключает ручки перетаскивания (они нужны только при ручной сортировке). */
    @SuppressLint("NotifyDataSetChanged")
    public void setDragEnabled(boolean enabled) {
        if (dragEnabled != enabled) {
            dragEnabled = enabled;
            notifyDataSetChanged();
        }
    }

    public ListItem getItem(int position) {
        return items.get(position);
    }

    /** Текущий порядок заметок на экране (без заголовков) — после перетаскивания. */
    public List<Note> getNotesInOrder() {
        List<Note> notes = new ArrayList<>();
        for (ListItem item : items) {
            if (!item.isHeader()) {
                notes.add(item.getNote());
            }
        }
        return notes;
    }

    /** Перемещение элемента во время drag&drop (данные в базу пишутся после отпускания). */
    public void moveItem(int from, int to) {
        if (from < to) {
            for (int i = from; i < to; i++) {
                Collections.swap(items, i, i + 1);
            }
        } else {
            for (int i = from; i > to; i--) {
                Collections.swap(items, i, i - 1);
            }
        }
        notifyItemMoved(from, to);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == ListItem.TYPE_HEADER) {
            View view = inflater.inflate(R.layout.item_header, parent, false);
            return new HeaderViewHolder(view);
        }
        View view = inflater.inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ListItem item = items.get(position);
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).bind(item);
        } else {
            ((NoteViewHolder) holder).bind(item.getNote());
        }
    }

    // ---------------------------------------------------------------------
    // ViewHolder'ы: держат ссылки на View одного элемента, чтобы не вызывать
    // findViewById при каждой прокрутке.
    // ---------------------------------------------------------------------

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final View colorMark;
        private final TextView title;
        private final TextView count;

        HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            colorMark = itemView.findViewById(R.id.header_color);
            title = itemView.findViewById(R.id.header_title);
            count = itemView.findViewById(R.id.header_count);
        }

        void bind(ListItem item) {
            title.setText(item.getHeaderTitle());
            count.setText(String.valueOf(item.getHeaderCount()));
            colorMark.setBackgroundTintList(ColorStateList.valueOf(item.getHeaderColor()));
        }
    }

    class NoteViewHolder extends RecyclerView.ViewHolder {
        private final TextView title;
        private final TextView date;
        private final TextView content;
        private final TextView category;
        private final ImageView dragHandle;

        @SuppressLint("ClickableViewAccessibility")
        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.note_title);
            date = itemView.findViewById(R.id.note_date);
            content = itemView.findViewById(R.id.note_content);
            category = itemView.findViewById(R.id.note_category);
            dragHandle = itemView.findViewById(R.id.note_drag_handle);

            // Нажатие на карточку — открыть заметку на редактирование.
            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onNoteClick(items.get(position).getNote());
                }
            });

            // Касание «ручки» сразу начинает перетаскивание (без долгого нажатия).
            dragHandle.setOnTouchListener((v, event) -> {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    listener.onStartDrag(this);
                }
                return false;
            });
        }

        void bind(Note note) {
            title.setText(note.getTitle());
            date.setText(dateFormat.format(new Date(note.getUpdatedAt())));

            String text = note.getContent();
            content.setText(text);
            content.setVisibility(text == null || text.isEmpty() ? View.GONE : View.VISIBLE);

            if (note.hasCategory()) {
                category.setVisibility(View.VISIBLE);
                category.setText(note.getCategoryName());
                category.setBackgroundTintList(ColorStateList.valueOf(note.getCategoryColor()));
            } else {
                category.setVisibility(View.GONE);
            }

            dragHandle.setVisibility(dragEnabled ? View.VISIBLE : View.GONE);
        }
    }

    private static boolean sameContent(ListItem a, ListItem b) {
        if (a.isHeader()) {
            return Objects.equals(a.getHeaderTitle(), b.getHeaderTitle())
                    && a.getHeaderCount() == b.getHeaderCount()
                    && a.getHeaderColor() == b.getHeaderColor();
        }
        Note x = a.getNote();
        Note y = b.getNote();
        return Objects.equals(x.getTitle(), y.getTitle())
                && Objects.equals(x.getContent(), y.getContent())
                && Objects.equals(x.getCategoryName(), y.getCategoryName())
                && x.getCategoryColor() == y.getCategoryColor()
                && x.getUpdatedAt() == y.getUpdatedAt();
    }
}
