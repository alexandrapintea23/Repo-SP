package com.example.eventcraft.model;

public class Event extends CompositeElement {
    protected Event() {
    }

    public Event(String name, String description) {
        super(name, description);
    }

    @Override
    public NodeType type() {
        return NodeType.EVENT;
    }

    @Override
    protected boolean allows(NodeType type) {
        return type == NodeType.CATEGORY;
    }
}
