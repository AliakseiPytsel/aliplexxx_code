package com.example.notes.ui;

import com.example.notes.data.Note;

import java.text.Collator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Превращает список заметок в список элементов для RecyclerView.
 * Без группировки — только заметки. С группировкой — заголовок категории, под ним её заметки;
 * группы по алфавиту, «Без категории» в конце. Порядок заметок внутри группы не меняется
 * (он уже задан выбранной сортировкой).
 */
public final class ListItemsBuilder {

    private ListItemsBuilder() {
    }

    public static List<ListItem> build(List<Note> notes, boolean grouped,
                                       String noCategoryTitle, int noCategoryColor) {
        List<ListItem> items = new ArrayList<>();
        if (!grouped) {
            for (Note note : notes) {
                items.add(ListItem.note(note));
            }
            return items;
        }

        // Раскладываем заметки по группам. LinkedHashMap помнит порядок появления групп.
        Map<Long, List<Note>> groups = new LinkedHashMap<>();
        List<Note> withoutCategory = new ArrayList<>();
        for (Note note : notes) {
            if (note.hasCategory()) {
                groups.computeIfAbsent(note.getCategoryId(), k -> new ArrayList<>()).add(note);
            } else {
                withoutCategory.add(note);
            }
        }

        // Группы по алфавиту (Collator сравнивает строки по правилам языка, в том числе кириллицу).
        Collator collator = Collator.getInstance();
        List<List<Note>> sortedGroups = new ArrayList<>(groups.values());
        sortedGroups.sort((a, b) -> collator.compare(
                a.get(0).getCategoryName(), b.get(0).getCategoryName()));

        for (List<Note> group : sortedGroups) {
            Note first = group.get(0);
            items.add(ListItem.header(first.getCategoryId(), first.getCategoryName(),
                    first.getCategoryColor(), group.size()));
            for (Note note : group) {
                items.add(ListItem.note(note));
            }
        }
        if (!withoutCategory.isEmpty()) {
            items.add(ListItem.header(null, noCategoryTitle, noCategoryColor, withoutCategory.size()));
            for (Note note : withoutCategory) {
                items.add(ListItem.note(note));
            }
        }
        return items;
    }
}
