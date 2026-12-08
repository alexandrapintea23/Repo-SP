package com.example.eventcraft.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class CompositeElement extends Element {
    private List<Element> children = new ArrayList<>();

    protected CompositeElement() {
    }

    protected CompositeElement(String name, String description) {
        super(name, description);
    }

    protected abstract boolean allows(NodeType type);

    @Override
    public List<Element> children() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public void add(Element child) {
        // Tipurile permise coboara mereu un nivel, ceea ce exclude si ciclurile.
        if (child == null || !allows(child.type())) {
            throw new IllegalArgumentException("Invalid child type for " + type() + ".");
        }
        if (child.getParent() != null || children.contains(child)) {
            throw new IllegalArgumentException("This element already belongs to a parent.");
        }
        children.add(child);
        child.setParent(this);
    }

    @Override
    public void remove(Element child) {
        if (!children.remove(child)) {
            throw new IllegalArgumentException("This element is not a child of " + type() + ".");
        }
        child.setParent(null);
    }
}
