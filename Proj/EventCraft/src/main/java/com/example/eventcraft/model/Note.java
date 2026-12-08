package com.example.eventcraft.model;

import com.example.eventcraft.visitor.Visitor;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("NOTE")
public class Note extends Element {
    @Column(name = "note_text", length = 2000)
    private String text;

    protected Note() {
    }

    public Note(String name, String text) {
        super(name, "");
        setText(text);
    }

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
    }

    @Override
    public NodeType type() {
        return NodeType.NOTE;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = requiredText(text, 2000, "Note text");
    }
}
