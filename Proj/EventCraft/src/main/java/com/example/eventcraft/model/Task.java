package com.example.eventcraft.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("TASK")
public class Task extends Element {
    private boolean completed;

    protected Task() {
    }

    public Task(String name, boolean completed) {
        super(name, "");
        setCompleted(completed);
    }

    @Override
    public NodeType type() {
        return NodeType.TASK;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}
