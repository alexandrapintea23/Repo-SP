package com.example.eventcraft.model;

import com.example.eventcraft.visitor.Visitor;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity(name = "CraftEvent")
@DiscriminatorValue("EVENT")
public class Event extends CompositeElement {
    protected Event() {
    }

    public Event(String name, String description) {
        super(name, description);
    }

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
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
