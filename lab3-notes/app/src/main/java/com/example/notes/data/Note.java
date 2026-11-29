package com.example.notes.data;

/**
 * Модель заметки — одна строка таблицы notes.
 * Обычный Java-класс без Android-зависимостей (поэтому его можно проверять unit-тестами).
 */
public class Note {

    private long id;              // _id в базе; 0 — заметка ещё не сохранена
    private String title;         // заголовок
    private String content;       // текст заметки
    private Long categoryId;      // категория (null — «Без категории»)
    private String categoryName;  // имя категории (подтягивается через LEFT JOIN)
    private int categoryColor;    // цвет категории
    private long createdAt;       // время создания, мс с 01.01.1970
    private long updatedAt;       // время последнего изменения
    private long position;        // порядок при ручной сортировке (drag&drop)

    public Note() {
    }

    public Note(String title, String content) {
        this.title = title;
        this.content = content;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public int getCategoryColor() { return categoryColor; }
    public void setCategoryColor(int categoryColor) { this.categoryColor = categoryColor; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public long getPosition() { return position; }
    public void setPosition(long position) { this.position = position; }

    public boolean hasCategory() {
        return categoryId != null;
    }
}
