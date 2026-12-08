package com.example.eventcraft.model;

import java.util.List;

public abstract class Element {
    private Long id;
    private CompositeElement parent;
    private String name;
    private String description;

    protected Element() {
    }

    protected Element(String name, String description) {
        rename(name, description);
    }

    public abstract NodeType type();

    public Long getId() {
        return id;
    }

    public CompositeElement getParent() {
        return parent;
    }

    void setParent(CompositeElement parent) {
        this.parent = parent;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public final void rename(String name, String description) {
        this.name = requiredText(name, 120, "Name");
        description = description == null ? "" : description.strip();
        if (description.length() > 2000) {
            throw new IllegalArgumentException("Description must have at most 2000 characters.");
        }
        this.description = description;
    }

    static String requiredText(String text, int limit, String field) {
        if (text == null || text.isBlank() || text.strip().length() > limit) {
            throw new IllegalArgumentException(field + " must have between 1 and " + limit + " characters.");
        }
        return text.strip();
    }

    public List<Element> children() {
        return List.of();
    }

    public void add(Element child) {
        throw new IllegalArgumentException("Leaf elements cannot have children.");
    }

    public void remove(Element child) {
        throw new IllegalArgumentException("Leaf elements cannot have children.");
    }
}
