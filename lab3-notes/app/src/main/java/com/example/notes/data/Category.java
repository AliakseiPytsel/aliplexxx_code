package com.example.notes.data;

/** Модель категории — одна строка таблицы categories. */
public class Category {

    /**
     * Палитра цветов (ARGB). Новой категории достаётся следующий цвет по кругу.
     * Цвета хранятся в базе числом, поэтому их можно поменять, не трогая старые записи.
     */
    public static final int[] PALETTE = {
            0xFF00897B, // бирюзовый
            0xFF5E35B1, // фиолетовый
            0xFFF4511E, // оранжевый
            0xFF1E88E5, // синий
            0xFFD81B60, // малиновый
            0xFF7CB342, // зелёный
            0xFF6D4C41, // коричневый
            0xFFFFB300  // жёлтый
    };

    private final long id;
    private final String name;
    private final int color;
    private final int noteCount; // сколько заметок в категории (для диалога «Категории»)

    public Category(long id, String name, int color, int noteCount) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.noteCount = noteCount;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public int getColor() { return color; }
    public int getNoteCount() { return noteCount; }

    /** Цвет для категории с порядковым номером index. */
    public static int colorForIndex(int index) {
        return PALETTE[Math.abs(index) % PALETTE.length];
    }

    /** ArrayAdapter показывает в выпадающем списке результат toString(). */
    @Override
    public String toString() {
        return name;
    }
}
