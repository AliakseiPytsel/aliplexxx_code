package com.example.notes.ui;

import com.example.notes.data.Note;

/**
 * Элемент списка RecyclerView: либо заголовок группы (категории), либо заметка.
 * Разные типы элементов → разные макеты и разные ViewHolder в адаптере.
 */
public final class ListItem {

    public static final int TYPE_HEADER = 0;
    public static final int TYPE_NOTE = 1;

    private final int type;
    private final Note note;          // для TYPE_NOTE
    private final Long categoryId;    // для TYPE_HEADER (null — «Без категории»)
    private final String headerTitle; // для TYPE_HEADER
    private final int headerColor;    // для TYPE_HEADER
    private final int headerCount;    // для TYPE_HEADER: сколько заметок в группе

    private ListItem(int type, Note note, Long categoryId, String headerTitle,
                     int headerColor, int headerCount) {
        this.type = type;
        this.note = note;
        this.categoryId = categoryId;
        this.headerTitle = headerTitle;
        this.headerColor = headerColor;
        this.headerCount = headerCount;
    }

    public static ListItem note(Note note) {
        return new ListItem(TYPE_NOTE, note, note.getCategoryId(), null, 0, 0);
    }

    public static ListItem header(Long categoryId, String title, int color, int count) {
        return new ListItem(TYPE_HEADER, null, categoryId, title, color, count);
    }

    public int getType() { return type; }
    public boolean isHeader() { return type == TYPE_HEADER; }
    public Note getNote() { return note; }
    public Long getCategoryId() { return categoryId; }
    public String getHeaderTitle() { return headerTitle; }
    public int getHeaderColor() { return headerColor; }
    public int getHeaderCount() { return headerCount; }

    /** Уникальный ключ элемента — нужен DiffUtil, чтобы понять, какой элемент куда переехал. */
    public String getKey() {
        return isHeader() ? "header:" + categoryId : "note:" + note.getId();
    }
}
