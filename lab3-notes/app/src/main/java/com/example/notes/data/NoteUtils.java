package com.example.notes.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Вспомогательные функции без Android-зависимостей — их проверяют unit-тесты.
 */
public final class NoteUtils {

    private NoteUtils() {
    }

    /**
     * Текст для поиска: заголовок и текст в нижнем регистре.
     * Встроенный в SQLite LIKE не различает регистр только у латиницы, а «Привет» и «привет»
     * для него разные строки. Поэтому храним отдельную колонку в нижнем регистре и ищем по ней.
     */
    public static String buildSearchText(String title, String content) {
        String t = title == null ? "" : title;
        String c = content == null ? "" : content;
        return (t + "\n" + c).toLowerCase(Locale.ROOT);
    }

    /**
     * Шаблон для LIKE: %запрос% в нижнем регистре. Символы %, _ и \ экранируются,
     * чтобы пользователь искал их буквально (в запросе используется ESCAPE '\').
     */
    public static String buildLikePattern(String query) {
        String lower = query.trim().toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder("%");
        for (char ch : lower.toCharArray()) {
            if (ch == '%' || ch == '_' || ch == '\\') {
                sb.append('\\');
            }
            sb.append(ch);
        }
        return sb.append('%').toString();
    }

    /**
     * Пересчёт позиций после перетаскивания.
     * На экране может быть видна только часть заметок (поиск, фильтр). Берём позиции именно
     * видимых заметок, сортируем их по возрастанию и раздаём заново в новом порядке.
     * Так скрытые заметки остаются на своих местах относительно остальных.
     *
     * @param notesInNewOrder заметки в том порядке, в каком их расставил пользователь
     * @return заметки, у которых позиция изменилась (только их нужно сохранить в базу)
     */
    public static List<Note> reassignPositions(List<Note> notesInNewOrder) {
        List<Long> positions = new ArrayList<>();
        for (Note note : notesInNewOrder) {
            positions.add(note.getPosition());
        }
        positions.sort(null);

        List<Note> changed = new ArrayList<>();
        for (int i = 0; i < notesInNewOrder.size(); i++) {
            Note note = notesInNewOrder.get(i);
            long newPosition = positions.get(i);
            if (note.getPosition() != newPosition) {
                note.setPosition(newPosition);
                changed.add(note);
            }
        }
        return changed;
    }
}
