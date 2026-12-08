package com.example.eventcraft.model;

public class Note extends Element {
    private String text;

    protected Note() {
    }

    public Note(String name, String text) {
        super(name, "");
        setText(text);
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
