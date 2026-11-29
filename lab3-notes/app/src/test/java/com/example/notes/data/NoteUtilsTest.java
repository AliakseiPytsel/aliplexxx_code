package com.example.notes.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class NoteUtilsTest {

    @Test
    public void searchTextIsLowerCaseForCyrillic() {
        assertEquals("купить молоко\nи хлеб", NoteUtils.buildSearchText("Купить МОЛОКО", "И хлеб"));
    }

    @Test
    public void searchTextHandlesNulls() {
        assertEquals("\n", NoteUtils.buildSearchText(null, null));
    }

    @Test
    public void likePatternWrapsAndLowercases() {
        assertEquals("%привет%", NoteUtils.buildLikePattern("  Привет "));
    }

    @Test
    public void likePatternEscapesWildcards() {
        assertEquals("%50\\% \\_x\\\\%", NoteUtils.buildLikePattern("50% _x\\"));
    }

    @Test
    public void reassignPositionsKeepsPoolOfPositions() {
        Note a = note(1, 10);
        Note b = note(2, 20);
        Note c = note(3, 30);
        // Пользователь перетащил c наверх: c, a, b
        List<Note> changed = NoteUtils.reassignPositions(Arrays.asList(c, a, b));

        assertEquals(10, c.getPosition());
        assertEquals(20, a.getPosition());
        assertEquals(30, b.getPosition());
        assertEquals(3, changed.size());
    }

    @Test
    public void reassignPositionsReturnsOnlyChangedNotes() {
        Note a = note(1, 1);
        Note b = note(2, 2);
        Note c = note(3, 3);
        // Поменяли местами только b и c
        List<Note> changed = NoteUtils.reassignPositions(Arrays.asList(a, c, b));

        assertEquals(2, changed.size());
        assertTrue(changed.contains(b));
        assertTrue(changed.contains(c));
        assertEquals(1, a.getPosition());
        assertEquals(2, c.getPosition());
        assertEquals(3, b.getPosition());
    }

    @Test
    public void sortOrderFromUnknownNameFallsBackToDefault() {
        assertEquals(SortOrder.UPDATED_DESC, SortOrder.fromName("nonsense"));
        assertEquals(SortOrder.UPDATED_DESC, SortOrder.fromName(null));
        assertEquals(SortOrder.MANUAL, SortOrder.fromName("MANUAL"));
    }

    @Test
    public void categoryColorsCycle() {
        assertEquals(Category.PALETTE[0], Category.colorForIndex(0));
        assertEquals(Category.PALETTE[0], Category.colorForIndex(Category.PALETTE.length));
    }

    private static Note note(long id, long position) {
        Note note = new Note("t" + id, "");
        note.setId(id);
        note.setPosition(position);
        return note;
    }
}
