package com.example.eventcraft.visitor;

import com.example.eventcraft.model.Activity;
import com.example.eventcraft.model.Category;
import com.example.eventcraft.model.Duration;
import com.example.eventcraft.model.Event;
import com.example.eventcraft.model.Expense;
import com.example.eventcraft.model.Note;
import com.example.eventcraft.model.Task;

public interface Visitor {
    void visit(Event event);
    void visit(Category category);
    void visit(Activity activity);
    void visit(Note note);
    void visit(Expense expense);
    void visit(Duration duration);
    void visit(Task task);
}
