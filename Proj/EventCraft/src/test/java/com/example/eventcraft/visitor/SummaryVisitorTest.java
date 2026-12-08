package com.example.eventcraft.visitor;

import com.example.eventcraft.dto.EventSummary;
import com.example.eventcraft.model.Activity;
import com.example.eventcraft.model.Category;
import com.example.eventcraft.model.Duration;
import com.example.eventcraft.model.Event;
import com.example.eventcraft.model.Expense;
import com.example.eventcraft.model.Note;
import com.example.eventcraft.model.Task;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SummaryVisitorTest {
    @Test
    void aggregatesCostsDurationsAndProgressAcrossCategories() {
        Event event = new Event("Festival", "");
        Category logistics = new Category("Logistics", "");
        Category performances = new Category("Performances", "");
        Activity setup = new Activity("Setup", "");
        Activity concert = new Activity("Concert", "");
        event.add(logistics);
        event.add(performances);
        logistics.add(setup);
        performances.add(concert);
        setup.add(new Expense("Equipment", new BigDecimal("125.40")));
        setup.add(new Expense("Signs", new BigDecimal("0.10")));
        setup.add(new Duration("Assembly", 120));
        setup.add(new Task("Install lights", true));
        setup.add(new Task("Run sound check", false));
        concert.add(new Expense("Artists", new BigDecimal("950.00")));
        concert.add(new Duration("Concert", 45));
        concert.add(new Task("Confirm the artists", true));
        concert.add(new Note("Backstage", "Print two passes."));

        SummaryVisitor visitor = new SummaryVisitor();
        event.accept(visitor);
        EventSummary summary = visitor.result();

        assertEquals(new BigDecimal("1075.50"), summary.totalCost());
        assertEquals(165L, summary.totalMinutes());
        assertEquals(2, summary.categoryCount());
        assertEquals(2, summary.activityCount());
        assertEquals(3, summary.taskCount());
        assertEquals(2, summary.completedTasks());
        assertEquals(1, summary.pendingTasks());
        assertEquals(new BigDecimal("66.67"), summary.completionPercentage());
        assertEquals(new BigDecimal("125.50"), summary.categoryCosts().get(0).cost());
        assertEquals("Performances", summary.categoryCosts().get(1).name());
        assertEquals(new BigDecimal("950.00"), summary.categoryCosts().get(1).cost());
    }

    @Test
    void returnsZeroProgressAndShowsEmptyCategories() {
        Event event = new Event("Empty festival", "");
        event.add(new Category("Logistics", ""));
        SummaryVisitor visitor = new SummaryVisitor();
        event.accept(visitor);
        EventSummary summary = visitor.result();

        assertEquals(new BigDecimal("0.00"), summary.totalCost());
        assertEquals(new BigDecimal("0.00"), summary.completionPercentage());
        assertEquals(0, summary.taskCount());
        assertEquals(0, summary.totalMinutes());
        assertEquals(new BigDecimal("0.00"), summary.categoryCosts().get(0).cost());
    }
}
