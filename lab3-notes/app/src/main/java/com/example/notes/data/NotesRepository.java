package com.example.notes.data;

import static com.example.notes.data.DatabaseHelper.*;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * Все операции с базой в одном месте (паттерн «репозиторий»).
 * Фрагменты не пишут SQL сами — они вызывают методы этого класса.
 *
 * Запросы маленькие (десятки–сотни строк), поэтому выполняются сразу в главном потоке:
 * так код проще читать. В «боевом» приложении их выносят в фоновый поток.
 */
public class NotesRepository {

    /** Фильтр по категории: показывать все заметки. */
    public static final long FILTER_ALL = -1;
    /** Фильтр по категории: только заметки без категории. */
    public static final long FILTER_NO_CATEGORY = -2;

    /** Общая часть SELECT: заметка + имя и цвет её категории (LEFT JOIN — заметка без категории тоже попадёт). */
    private static final String SELECT_NOTES =
            "SELECT n." + NOTE_ID + ", n." + NOTE_TITLE + ", n." + NOTE_CONTENT
                    + ", n." + NOTE_CATEGORY_ID + ", n." + NOTE_CREATED_AT + ", n." + NOTE_UPDATED_AT
                    + ", n." + NOTE_POSITION
                    + ", c." + CATEGORY_NAME + " AS category_name"
                    + ", c." + CATEGORY_COLOR + " AS category_color"
                    + " FROM " + TABLE_NOTES + " n"
                    + " LEFT JOIN " + TABLE_CATEGORIES + " c ON n." + NOTE_CATEGORY_ID + " = c." + CATEGORY_ID;

    private final DatabaseHelper helper;

    public NotesRepository(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    // =====================================================================
    // Заметки
    // =====================================================================

    /**
     * Список заметок с поиском, фильтром по категории и сортировкой.
     *
     * @param query          строка поиска (пустая — без поиска)
     * @param categoryFilter FILTER_ALL, FILTER_NO_CATEGORY или id категории
     * @param order          порядок сортировки
     */
    public List<Note> getNotes(String query, long categoryFilter, SortOrder order) {
        StringBuilder sql = new StringBuilder(SELECT_NOTES);
        List<String> args = new ArrayList<>();
        List<String> conditions = new ArrayList<>();

        if (query != null && !query.trim().isEmpty()) {
            // Значение передаётся через «?», а не склейкой строк, — так нет SQL-инъекций.
            conditions.add("n." + NOTE_SEARCH_TEXT + " LIKE ? ESCAPE '\\'");
            args.add(NoteUtils.buildLikePattern(query));
        }
        if (categoryFilter == FILTER_NO_CATEGORY) {
            conditions.add("n." + NOTE_CATEGORY_ID + " IS NULL");
        } else if (categoryFilter != FILTER_ALL) {
            conditions.add("n." + NOTE_CATEGORY_ID + " = ?");
            args.add(String.valueOf(categoryFilter));
        }
        if (!conditions.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", conditions));
        }
        sql.append(" ORDER BY ").append(order.getOrderBy());

        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        // try-with-resources закроет Cursor автоматически, даже если случится исключение.
        try (Cursor cursor = db.rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (cursor.moveToNext()) {
                notes.add(readNote(cursor));
            }
        }
        return notes;
    }

    /** Одна заметка по id или null, если её нет. */
    public Note getNote(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = SELECT_NOTES + " WHERE n." + NOTE_ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(id)})) {
            return cursor.moveToFirst() ? readNote(cursor) : null;
        }
    }

    /** Добавление новой заметки. Новая заметка встаёт в начало ручного порядка. Возвращает её id. */
    public long insertNote(Note note) {
        SQLiteDatabase db = helper.getWritableDatabase();
        long now = System.currentTimeMillis();
        long minPosition = DatabaseUtils.longForQuery(db,
                "SELECT IFNULL(MIN(" + NOTE_POSITION + "), 0) FROM " + TABLE_NOTES, null);

        note.setCreatedAt(now);
        note.setUpdatedAt(now);
        note.setPosition(minPosition - 1);

        ContentValues values = toContentValues(note);
        long id = db.insert(TABLE_NOTES, null, values);
        note.setId(id);
        return id;
    }

    /** Сохранение изменений существующей заметки. */
    public void updateNote(Note note) {
        note.setUpdatedAt(System.currentTimeMillis());
        ContentValues values = toContentValues(note);
        helper.getWritableDatabase().update(TABLE_NOTES, values,
                NOTE_ID + " = ?", new String[]{String.valueOf(note.getId())});
    }

    public void deleteNote(long id) {
        helper.getWritableDatabase().delete(TABLE_NOTES,
                NOTE_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Удаляет все заметки, возвращает их количество. */
    public int deleteAllNotes() {
        return helper.getWritableDatabase().delete(TABLE_NOTES, "1", null);
    }

    /**
     * Возврат удалённой заметки (кнопка «Отменить» в Snackbar).
     * Вставляем с тем же id, датами и позицией, поэтому заметка встаёт на прежнее место.
     */
    public void restoreNote(Note note) {
        SQLiteDatabase db = helper.getWritableDatabase();
        // Пока заметка была удалена, её категорию тоже могли удалить.
        if (note.getCategoryId() != null && !categoryExists(db, note.getCategoryId())) {
            note.setCategoryId(null);
        }
        ContentValues values = toContentValues(note);
        values.put(NOTE_ID, note.getId());
        db.insert(TABLE_NOTES, null, values);
    }

    /** Сохраняет новые позиции после drag&drop — одной транзакцией. */
    public void updatePositions(List<Note> notes) {
        if (notes.isEmpty()) {
            return;
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            for (Note note : notes) {
                ContentValues values = new ContentValues();
                values.put(NOTE_POSITION, note.getPosition());
                db.update(TABLE_NOTES, values, NOTE_ID + " = ?",
                        new String[]{String.valueOf(note.getId())});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // =====================================================================
    // Категории
    // =====================================================================

    /** Все категории по алфавиту и число заметок в каждой. */
    public List<Category> getCategories() {
        String sql = "SELECT c." + CATEGORY_ID + ", c." + CATEGORY_NAME + ", c." + CATEGORY_COLOR
                + ", COUNT(n." + NOTE_ID + ") AS note_count"
                + " FROM " + TABLE_CATEGORIES + " c"
                + " LEFT JOIN " + TABLE_NOTES + " n ON n." + NOTE_CATEGORY_ID + " = c." + CATEGORY_ID
                + " GROUP BY c." + CATEGORY_ID
                + " ORDER BY c." + CATEGORY_NAME + " COLLATE LOCALIZED";
        List<Category> categories = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                categories.add(new Category(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getInt(2),
                        cursor.getInt(3)));
            }
        }
        return categories;
    }

    /**
     * Находит категорию по имени (без учёта регистра) или создаёт новую.
     * Пустое имя означает «Без категории» — возвращается null.
     */
    public Long findOrCreateCategory(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        String trimmed = name.trim();
        SQLiteDatabase db = helper.getWritableDatabase();
        try (Cursor cursor = db.query(TABLE_CATEGORIES, new String[]{CATEGORY_ID},
                CATEGORY_NAME + " = ? COLLATE NOCASE", new String[]{trimmed},
                null, null, null)) {
            if (cursor.moveToFirst()) {
                return cursor.getLong(0);
            }
        }
        // Кириллицу COLLATE NOCASE не сравнивает без учёта регистра — проверим вручную.
        for (Category category : getCategories()) {
            if (category.getName().equalsIgnoreCase(trimmed)) {
                return category.getId();
            }
        }
        int count = (int) DatabaseUtils.queryNumEntries(db, TABLE_CATEGORIES);
        ContentValues values = new ContentValues();
        values.put(CATEGORY_NAME, trimmed);
        values.put(CATEGORY_COLOR, Category.colorForIndex(count));
        return db.insert(TABLE_CATEGORIES, null, values);
    }

    /** Удаляет категорию; её заметки остаются, но становятся «Без категории». */
    public void deleteCategory(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.putNull(NOTE_CATEGORY_ID);
            db.update(TABLE_NOTES, values, NOTE_CATEGORY_ID + " = ?", new String[]{String.valueOf(id)});
            db.delete(TABLE_CATEGORIES, CATEGORY_ID + " = ?", new String[]{String.valueOf(id)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // =====================================================================
    // Вспомогательные методы
    // =====================================================================

    /** Читает текущую строку Cursor в объект Note. */
    private static Note readNote(Cursor cursor) {
        Note note = new Note();
        note.setId(cursor.getLong(cursor.getColumnIndexOrThrow(NOTE_ID)));
        note.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(NOTE_TITLE)));
        note.setContent(cursor.getString(cursor.getColumnIndexOrThrow(NOTE_CONTENT)));

        int categoryIdIndex = cursor.getColumnIndexOrThrow(NOTE_CATEGORY_ID);
        if (!cursor.isNull(categoryIdIndex)) {
            note.setCategoryId(cursor.getLong(categoryIdIndex));
            note.setCategoryName(cursor.getString(cursor.getColumnIndexOrThrow("category_name")));
            note.setCategoryColor(cursor.getInt(cursor.getColumnIndexOrThrow("category_color")));
        }

        note.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(NOTE_CREATED_AT)));
        note.setUpdatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(NOTE_UPDATED_AT)));
        note.setPosition(cursor.getLong(cursor.getColumnIndexOrThrow(NOTE_POSITION)));
        return note;
    }

    /** Поля заметки → ContentValues (пары «колонка — значение» для insert/update). */
    private static ContentValues toContentValues(Note note) {
        ContentValues values = new ContentValues();
        values.put(NOTE_TITLE, note.getTitle());
        values.put(NOTE_CONTENT, note.getContent() == null ? "" : note.getContent());
        if (note.getCategoryId() == null) {
            values.putNull(NOTE_CATEGORY_ID);
        } else {
            values.put(NOTE_CATEGORY_ID, note.getCategoryId());
        }
        values.put(NOTE_CREATED_AT, note.getCreatedAt());
        values.put(NOTE_UPDATED_AT, note.getUpdatedAt());
        values.put(NOTE_POSITION, note.getPosition());
        values.put(NOTE_SEARCH_TEXT, NoteUtils.buildSearchText(note.getTitle(), note.getContent()));
        return values;
    }

    private static boolean categoryExists(SQLiteDatabase db, long categoryId) {
        return DatabaseUtils.queryNumEntries(db, TABLE_CATEGORIES,
                CATEGORY_ID + " = ?", new String[]{String.valueOf(categoryId)}) > 0;
    }
}
