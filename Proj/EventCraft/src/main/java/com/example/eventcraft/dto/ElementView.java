package com.example.eventcraft.dto;

import com.example.eventcraft.model.Duration;
import com.example.eventcraft.model.Element;
import com.example.eventcraft.model.Expense;
import com.example.eventcraft.model.NodeType;
import com.example.eventcraft.model.Note;
import com.example.eventcraft.model.Task;

import java.math.BigDecimal;
import java.util.List;

public record ElementView(long id, NodeType type, String name, String description, String text,
                          BigDecimal amount, Integer minutes, Boolean completed,
                          List<ElementView> children) {
    public static ElementView from(Element element) {
        return new ElementView(
                element.getId(), element.type(), element.getName(), element.getDescription(),
                element instanceof Note note ? note.getText() : null,
                element instanceof Expense expense ? expense.getAmount() : null,
                element instanceof Duration duration ? duration.getMinutes() : null,
                element instanceof Task task ? task.isCompleted() : null,
                element.children().stream().map(ElementView::from).toList());
    }
}
