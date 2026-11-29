package com.example.notes.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.notes.data.Note;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class ListItemsBuilderTest {

    private static final String NO_CATEGORY = "Без категории";

    @Test
    public void withoutGroupingReturnsOnlyNotesInSameOrder() {
        Note a = note(1, null, null);
        Note b = note(2, 5L, "Работа");
        List<ListItem> items = ListItemsBuilder.build(Arrays.asList(a, b), false, NO_CATEGORY, 0);

        assertEquals(2, items.size());
        assertFalse(items.get(0).isHeader());
        assertEquals(a, items.get(0).getNote());
        assertEquals(b, items.get(1).getNote());
    }

    @Test
    public void groupingAddsHeadersSortedByNameAndNoCategoryLast() {
        Note n1 = note(1, null, null);
        Note n2 = note(2, 2L, "Учёба");
        Note n3 = note(3, 1L, "Работа");
        Note n4 = note(4, 2L, "Учёба");

        List<ListItem> items = ListItemsBuilder.build(
                Arrays.asList(n1, n2, n3, n4), true, NO_CATEGORY, 0);

        // Работа: n3 | Учёба: n2, n4 | Без категории: n1
        assertEquals(7, items.size());
        assertHeader(items.get(0), "Работа", 1);
        assertEquals(n3, items.get(1).getNote());
        assertHeader(items.get(2), "Учёба", 2);
        assertEquals(n2, items.get(3).getNote());
        assertEquals(n4, items.get(4).getNote());
        assertHeader(items.get(5), NO_CATEGORY, 1);
        assertNull(items.get(5).getCategoryId());
        assertEquals(n1, items.get(6).getNote());
    }

    @Test
    public void groupingEmptyListGivesNoHeaders() {
        assertTrue(ListItemsBuilder.build(Arrays.asList(), true, NO_CATEGORY, 0).isEmpty());
    }

    @Test
    public void keysAreUniqueForHeadersAndNotes() {
        Note n = note(7, 3L, "Личное");
        List<ListItem> items = ListItemsBuilder.build(Arrays.asList(n), true, NO_CATEGORY, 0);
        assertEquals("header:3", items.get(0).getKey());
        assertEquals("note:7", items.get(1).getKey());
    }

    private static void assertHeader(ListItem item, String title, int count) {
        assertTrue(item.isHeader());
        assertEquals(title, item.getHeaderTitle());
        assertEquals(count, item.getHeaderCount());
    }

    private static Note note(long id, Long categoryId, String categoryName) {
        Note note = new Note("Заметка " + id, "");
        note.setId(id);
        note.setCategoryId(categoryId);
        note.setCategoryName(categoryName);
        return note;
    }
}
