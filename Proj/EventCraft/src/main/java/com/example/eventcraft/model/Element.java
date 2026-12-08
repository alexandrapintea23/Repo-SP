package com.example.eventcraft.model;

import com.example.eventcraft.visitor.Visitor;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.List;

@Entity
@Table(name = "eventcraft_elements")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "element_type")
public abstract class Element {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private CompositeElement parent;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 2000)
    private String description;

    protected Element() {
    }

    protected Element(String name, String description) {
        rename(name, description);
    }

    public abstract NodeType type();

    public abstract void accept(Visitor visitor);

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
