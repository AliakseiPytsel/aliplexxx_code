package com.example.notes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.notes.R;

/**
 * SQLiteOpenHelper создаёт файл базы notes.db при первом обращении (onCreate)
 * и обновляет схему при увеличении DATABASE_VERSION (onUpgrade).
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "notes.db";
    private static final int DATABASE_VERSION = 1;

    // ---------- Таблица категорий ----------
    public static final String TABLE_CATEGORIES = "categories";
    public static final String CATEGORY_ID = "_id";
    public static final String CATEGORY_NAME = "name";
    public static final String CATEGORY_COLOR = "color";

    // ---------- Таблица заметок ----------
    public static final String TABLE_NOTES = "notes";
    public static final String NOTE_ID = "_id";
    public static final String NOTE_TITLE = "title";
    public static final String NOTE_CONTENT = "content";
    public static final String NOTE_CATEGORY_ID = "category_id";
    public static final String NOTE_CREATED_AT = "created_at";
    public static final String NOTE_UPDATED_AT = "updated_at";
    public static final String NOTE_POSITION = "position";
    public static final String NOTE_SEARCH_TEXT = "search_text";

    private static final String SQL_CREATE_CATEGORIES =
            "CREATE TABLE " + TABLE_CATEGORIES + " ("
                    + CATEGORY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + CATEGORY_NAME + " TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                    + CATEGORY_COLOR + " INTEGER NOT NULL)";

    private static final String SQL_CREATE_NOTES =
            "CREATE TABLE " + TABLE_NOTES + " ("
                    + NOTE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + NOTE_TITLE + " TEXT NOT NULL, "
                    + NOTE_CONTENT + " TEXT NOT NULL DEFAULT '', "
                    + NOTE_CATEGORY_ID + " INTEGER REFERENCES " + TABLE_CATEGORIES
                    + "(" + CATEGORY_ID + ") ON DELETE SET NULL, "
                    + NOTE_CREATED_AT + " INTEGER NOT NULL, "
                    + NOTE_UPDATED_AT + " INTEGER NOT NULL, "
                    + NOTE_POSITION + " INTEGER NOT NULL DEFAULT 0, "
                    + NOTE_SEARCH_TEXT + " TEXT NOT NULL DEFAULT '')";

    private static volatile DatabaseHelper instance;

    /**
     * Один помощник на всё приложение (Singleton): так все экраны работают с одним
     * соединением, а Activity не «утекает» — храним только ApplicationContext.
     */
    public static DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (DatabaseHelper.class) {
                if (instance == null) {
                    instance = new DatabaseHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private final Context appContext;

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        appContext = context;
    }

    /** Вызывается при каждом открытии базы: включаем внешние ключи (в SQLite они выключены по умолчанию). */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    /** Вызывается один раз, когда файла базы ещё нет: создаём таблицы и стартовые категории. */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_CATEGORIES);
        db.execSQL(SQL_CREATE_NOTES);

        String[] defaults = appContext.getResources().getStringArray(R.array.default_categories);
        for (int i = 0; i < defaults.length; i++) {
            ContentValues values = new ContentValues();
            values.put(CATEGORY_NAME, defaults[i]);
            values.put(CATEGORY_COLOR, Category.colorForIndex(i));
            db.insert(TABLE_CATEGORIES, null, values);
        }
    }

    /** Вызывается, если DATABASE_VERSION увеличили. Для учебного проекта просто пересоздаём таблицы. */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CATEGORIES);
        onCreate(db);
    }
}
