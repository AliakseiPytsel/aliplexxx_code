package com.example.notes;

/** Заметка — одна строка таблицы notes. */
public class Note {
    public long id;          // номер в базе
    public String title;     // заголовок
    public String content;   // текст
    public String category;  // категория
    public long date;        // дата изменения (миллисекунды)
    public int position;     // порядок при ручной сортировке (drag&drop)
}
