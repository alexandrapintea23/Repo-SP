package com.example.eventcraft.command;

import com.example.eventcraft.service.EventService;

public record DeleteCommand(EventService receiver, long eventId, Long elementId) implements Command<Void> {
    @Override
    public Void execute() {
        if (elementId == null) {
            receiver.deleteEvent(eventId);
        } else {
            receiver.deleteElement(eventId, elementId);
        }
        return null;
    }
}
