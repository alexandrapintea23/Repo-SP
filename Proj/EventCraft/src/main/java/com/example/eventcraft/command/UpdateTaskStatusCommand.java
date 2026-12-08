package com.example.eventcraft.command;

import com.example.eventcraft.dto.ElementView;
import com.example.eventcraft.service.EventService;

public record UpdateTaskStatusCommand(EventService receiver, long eventId, long taskId, Boolean completed)
        implements Command<ElementView> {

    @Override
    public ElementView execute() {
        return receiver.updateTaskStatus(eventId, taskId, completed);
    }
}
