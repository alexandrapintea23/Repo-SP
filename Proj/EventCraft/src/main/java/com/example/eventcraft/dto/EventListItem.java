package com.example.eventcraft.dto;

import com.example.eventcraft.model.Event;

public record EventListItem(long id, String name) {
    public static EventListItem from(Event event) {
        return new EventListItem(event.getId(), event.getName());
    }
}
