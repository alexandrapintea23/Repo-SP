package com.example.eventcraft.model;

public class Activity extends CompositeElement {
    protected Activity() {
    }

    public Activity(String name, String description) {
        super(name, description);
    }

    @Override
    public NodeType type() {
        return NodeType.ACTIVITY;
    }

    @Override
    protected boolean allows(NodeType type) {
        return switch (type) {
            case NOTE, EXPENSE, DURATION, TASK -> true;
            default -> false;
        };
    }
}
