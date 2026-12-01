package com.example.notes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** Работа с базой SQLite: создание таблицы и все запросы к ней. */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "notes.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE = "notes";
    private static final String COL_ID = "_id";
    private static final String COL_TITLE = "title";
    private static final String COL_CONTENT = "content";
    private static final String COL_CATEGORY = "category";
    private static final String COL_DATE = "date";
    private static final String COL_POSITION = "position";

    // Варианты сортировки — готовые куски для ORDER BY
    public static final String SORT_DATE = "date DESC";                       // сначала новые
    public static final String SORT_TITLE = "title COLLATE LOCALIZED ASC";    // по алфавиту
    public static final String SORT_MANUAL = "position ASC";                  // вручную

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    /** Вызывается один раз, когда базы ещё нет: создаём таблицу. */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_CONTENT + " TEXT, "
                + COL_CATEGORY + " TEXT, "
                + COL_DATE + " INTEGER, "
                + COL_POSITION + " INTEGER)");
    }

    /** Вызывается, если увеличили DB_VERSION: пересоздаём таблицу. */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    /** Все заметки. grouped = true — сначала по категории (для группировки), потом по выбранной сортировке. */
    public List<Note> getNotes(String sort, boolean grouped) {
        String orderBy = grouped ? COL_CATEGORY + " COLLATE LOCALIZED, " + sort : sort;
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE, null, null, null, null, null, orderBy);
        while (cursor.moveToNext()) {
            notes.add(readNote(cursor));
        }
        cursor.close();
        return notes;
    }

    /** Одна заметка по id (или null, если не нашлась). */
    public Note getNote(long id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE, null, COL_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null);
        Note note = null;
        if (cursor.moveToFirst()) {
            note = readNote(cursor);
        }
        cursor.close();
        return note;
    }

    /** Добавление. Новая заметка встаёт первой в ручном порядке. */
    public void addNote(Note note) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor cursor = db.rawQuery("SELECT MIN(" + COL_POSITION + ") FROM " + TABLE, null);
        int minPosition = 0;
        if (cursor.moveToFirst()) {
            minPosition = cursor.getInt(0);
        }
        cursor.close();

        note.position = minPosition - 1;
        note.date = System.currentTimeMillis();
        db.insert(TABLE, null, toValues(note));
    }

    public void updateNote(Note note) {
        note.date = System.currentTimeMillis();
        getWritableDatabase().update(TABLE, toValues(note), COL_ID + " = ?",
                new String[]{String.valueOf(note.id)});
    }

    public void deleteNote(long id) {
        getWritableDatabase().delete(TABLE, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Сохраняет порядок после перетаскивания: позиция = номер в списке. */
    public void savePositions(List<Note> notes) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (int i = 0; i < notes.size(); i++) {
                ContentValues values = new ContentValues();
                values.put(COL_POSITION, i);
                db.update(TABLE, values, COL_ID + " = ?",
                        new String[]{String.valueOf(notes.get(i).id)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Строка Cursor → объект Note. */
    private Note readNote(Cursor cursor) {
        Note note = new Note();
        note.id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
        note.title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE));
        note.content = cursor.getString(cursor.getColumnIndexOrThrow(COL_CONTENT));
        note.category = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY));
        note.date = cursor.getLong(cursor.getColumnIndexOrThrow(COL_DATE));
        note.position = cursor.getInt(cursor.getColumnIndexOrThrow(COL_POSITION));
        return note;
    }

    /** Объект Note → ContentValues (пары «колонка — значение») для insert/update. */
    private ContentValues toValues(Note note) {
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, note.title);
        values.put(COL_CONTENT, note.content);
        values.put(COL_CATEGORY, note.category);
        values.put(COL_DATE, note.date);
        values.put(COL_POSITION, note.position);
        return values;
    }
}
