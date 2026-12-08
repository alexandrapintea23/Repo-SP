package com.example.eventcraft.visitor;

import com.example.eventcraft.dto.EventSummary;
import com.example.eventcraft.dto.EventSummary.CategoryCost;
import com.example.eventcraft.model.Activity;
import com.example.eventcraft.model.Category;
import com.example.eventcraft.model.CompositeElement;
import com.example.eventcraft.model.Duration;
import com.example.eventcraft.model.Event;
import com.example.eventcraft.model.Expense;
import com.example.eventcraft.model.Note;
import com.example.eventcraft.model.Task;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class SummaryVisitor implements Visitor {
    private final List<CategoryCost> categoryCosts = new ArrayList<>();
    private BigDecimal totalCost = BigDecimal.ZERO.setScale(2);
    private long minutes;
    private int activities;
    private int tasks;
    private int completed;

    @Override
    public void visit(Event event) {
        visitChildren(event);
    }

    @Override
    public void visit(Category category) {
        BigDecimal costBeforeCategory = totalCost;
        visitChildren(category);
        categoryCosts.add(new CategoryCost(category.getId(), category.getName(), totalCost.subtract(costBeforeCategory)));
    }

    @Override
    public void visit(Activity activity) {
        activities++;
        visitChildren(activity);
    }

    @Override
    public void visit(Note note) {
        // Notitele nu contribuie la statistici.
    }

    @Override
    public void visit(Expense expense) {
        totalCost = totalCost.add(expense.getAmount());
    }

    @Override
    public void visit(Duration duration) {
        minutes += duration.getMinutes();
    }

    @Override
    public void visit(Task task) {
        tasks++;
        if (task.isCompleted()) {
            completed++;
        }
    }

    public EventSummary result() {
        BigDecimal percentage = tasks == 0 ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(100L * completed).divide(BigDecimal.valueOf(tasks), 2, RoundingMode.HALF_UP);
        return new EventSummary(totalCost, minutes, categoryCosts.size(), activities, tasks, completed,
                tasks - completed, percentage, List.copyOf(categoryCosts));
    }

    private void visitChildren(CompositeElement parent) {
        parent.children().forEach(child -> child.accept(this));
    }
}
