package com.example.eventcraft.command;

import com.example.eventcraft.dto.ElementInput;
import com.example.eventcraft.dto.ElementView;
import com.example.eventcraft.service.EventService;

public record UpdateCommand(EventService receiver, long eventId, Long elementId, ElementInput input)
        implements Command<ElementView> {

    @Override
    public ElementView execute() {
        if (elementId == null) {
            return receiver.updateEvent(eventId, input);
        }
        return receiver.updateElement(eventId, elementId, input);
    }
}
