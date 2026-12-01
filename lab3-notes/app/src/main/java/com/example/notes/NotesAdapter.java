package com.example.notes;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Адаптер: связывает список заметок с RecyclerView. */
public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {

    /** Что делать при нажатии на заметку (решает фрагмент). */
    public interface OnNoteClickListener {
        void onNoteClick(Note note);
    }

    private List<Note> notes = new ArrayList<>();
    private boolean grouped;
    private final OnNoteClickListener listener;
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());

    public NotesAdapter(OnNoteClickListener listener) {
        this.listener = listener;
    }

    public void setNotes(List<Note> notes, boolean grouped) {
        this.notes = notes;
        this.grouped = grouped;
        notifyDataSetChanged();
    }

    public List<Note> getNotes() {
        return notes;
    }

    /** Перемещение заметки при перетаскивании. */
    public void moveNote(int from, int to) {
        Collections.swap(notes, from, to);
        notifyItemMoved(from, to);
    }

    /** Создаём новую карточку из XML (вызывается, только когда нечего переиспользовать). */
    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    /** Заполняем карточку данными заметки номер position. */
    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = notes.get(position);
        holder.title.setText(note.title);
        holder.content.setText(note.content);
        holder.date.setText(dateFormat.format(new Date(note.date)));
        holder.category.setText(note.category);

        // Группировка: заголовок категории показываем над первой заметкой каждой категории
        boolean firstInGroup = position == 0
                || !note.category.equals(notes.get(position - 1).category);
        if (grouped && firstInGroup) {
            holder.groupHeader.setVisibility(View.VISIBLE);
            holder.groupHeader.setText(note.category);
        } else {
            holder.groupHeader.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onNoteClick(note));
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    /** ViewHolder хранит ссылки на View одной карточки, чтобы не искать их каждый раз. */
    static class NoteViewHolder extends RecyclerView.ViewHolder {
        final TextView groupHeader, title, date, content, category;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            groupHeader = itemView.findViewById(R.id.group_header);
            title = itemView.findViewById(R.id.note_title);
            date = itemView.findViewById(R.id.note_date);
            content = itemView.findViewById(R.id.note_content);
            category = itemView.findViewById(R.id.note_category);
        }
    }
}
