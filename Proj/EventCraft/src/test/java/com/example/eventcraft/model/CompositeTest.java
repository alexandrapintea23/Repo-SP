package com.example.eventcraft.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class CompositeTest {
    @Test
    void buildsTreeAndDetachesChildren() {
        Event event = new Event("Festival", "");
        Category category = new Category("Logistics", "");
        Activity activity = new Activity("Stage", "");
        Note note = new Note("Crew", "Call before setup");
        Expense expense = new Expense("Rental", new BigDecimal("25.50"));
        Duration duration = new Duration("Setup", 60);
        Task task = new Task("Test lights", false);

        event.add(category);
        category.add(activity);
        activity.add(note);
        activity.add(expense);
        activity.add(duration);
        activity.add(task);

        assertIterableEquals(java.util.List.of(note, expense, duration, task), activity.children());
        assertSame(event, category.getParent());
        assertSame(category, activity.getParent());
        assertSame(activity, expense.getParent());
        assertTrue(note.children().isEmpty());

        activity.remove(expense);
        assertNull(expense.getParent());
        assertFalse(activity.children().contains(expense));
    }

    @Test
    void rejectsWrongPositionsCyclesAndMultipleParents() {
        Event event = new Event("Festival", "");
        Category category = new Category("Logistics", "");
        Activity activity = new Activity("Stage", "");
        Task task = new Task("Test lights", false);
        event.add(category);
        category.add(activity);
        activity.add(task);

        assertThrows(IllegalArgumentException.class, () -> event.add(activity));
        assertThrows(IllegalArgumentException.class, () -> category.add(task));
        assertThrows(IllegalArgumentException.class, () -> activity.add(category));
        assertThrows(IllegalArgumentException.class, () -> event.add(event));
        assertThrows(IllegalArgumentException.class, () -> task.add(activity));
        assertThrows(IllegalArgumentException.class, () -> activity.add(task));
        assertThrows(IllegalArgumentException.class, () -> new Activity("Other", "").add(task));
        assertThrows(IllegalArgumentException.class, () -> event.remove(task));
        assertThrows(UnsupportedOperationException.class, () -> activity.children().clear());
    }
}
