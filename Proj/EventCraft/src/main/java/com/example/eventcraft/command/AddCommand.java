package com.example.eventcraft.command;

import com.example.eventcraft.dto.CreateElementRequest;
import com.example.eventcraft.dto.ElementInput;
import com.example.eventcraft.dto.ElementView;
import com.example.eventcraft.service.EventService;

public record AddCommand(EventService receiver, Long eventId, CreateElementRequest request)
        implements Command<ElementView> {

    public AddCommand(EventService receiver, ElementInput input) {
        this(receiver, null, new CreateElementRequest(null, null, input));
    }

    @Override
    public ElementView execute() {
        if (eventId == null) {
            return receiver.createEvent(request.data());
        }
        return receiver.addElement(eventId, request.parentId(), request.type(), request.data());
    }
}
