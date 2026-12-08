package com.example.eventcraft.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("DURATION")
public class Duration extends Element {
    private int minutes;

    protected Duration() {
    }

    public Duration(String name, Integer minutes) {
        super(name, "");
        setMinutes(minutes);
    }

    @Override
    public NodeType type() {
        return NodeType.DURATION;
    }

    public int getMinutes() {
        return minutes;
    }

    public void setMinutes(Integer minutes) {
        if (minutes == null || minutes < 0) {
            throw new IllegalArgumentException("Minutes must be a non-negative integer.");
        }
        this.minutes = minutes;
    }
}
