package com.example.eventcraft.model;

import com.example.eventcraft.visitor.Visitor;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("CATEGORY")
public class Category extends CompositeElement {
    protected Category() {
    }

    public Category(String name, String description) {
        super(name, description);
    }

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    @Override
    public NodeType type() {
        return NodeType.CATEGORY;
    }

    @Override
    protected boolean allows(NodeType type) {
        return type == NodeType.ACTIVITY;
    }
}
