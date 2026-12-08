package com.example.eventcraft.controller;

import com.example.eventcraft.command.AddCommand;
import com.example.eventcraft.command.CommandExecutor;
import com.example.eventcraft.command.DeleteCommand;
import com.example.eventcraft.command.UpdateCommand;
import com.example.eventcraft.command.UpdateTaskStatusCommand;
import com.example.eventcraft.dto.CreateElementRequest;
import com.example.eventcraft.dto.ElementInput;
import com.example.eventcraft.dto.ElementView;
import com.example.eventcraft.dto.EventListItem;
import com.example.eventcraft.dto.EventSummary;
import com.example.eventcraft.dto.TaskStatusInput;
import com.example.eventcraft.service.EventService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {
    private final EventService events;
    private final CommandExecutor commands;

    public EventController(EventService events, CommandExecutor commands) {
        this.events = events;
        this.commands = commands;
    }

    @GetMapping
    public List<EventListItem> list() {
        return events.listEvents();
    }

    @GetMapping("/{eventId}")
    public ElementView event(@PathVariable long eventId) {
        return events.getEvent(eventId);
    }

    @GetMapping("/{eventId}/summary")
    public EventSummary summary(@PathVariable long eventId) {
        return events.getSummary(eventId);
    }

    @PostMapping
    public ResponseEntity<ElementView> createEvent(@RequestBody ElementInput input) {
        ElementView event = commands.execute(new AddCommand(events, input));
        return ResponseEntity.created(URI.create("/api/events/" + event.id())).body(event);
    }

    @PutMapping("/{eventId}")
    public ElementView updateEvent(@PathVariable long eventId, @RequestBody ElementInput input) {
        return commands.execute(new UpdateCommand(events, eventId, null, input));
    }

    @DeleteMapping("/{eventId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEvent(@PathVariable long eventId) {
        commands.execute(new DeleteCommand(events, eventId, null));
    }

    @GetMapping("/{eventId}/elements/{elementId}")
    public ElementView element(@PathVariable long eventId, @PathVariable long elementId) {
        return events.getElement(eventId, elementId);
    }

    @PostMapping("/{eventId}/elements")
    public ResponseEntity<ElementView> createElement(@PathVariable long eventId,
                                                     @RequestBody CreateElementRequest request) {
        ElementView element = commands.execute(new AddCommand(events, eventId, request));
        URI location = URI.create("/api/events/" + eventId + "/elements/" + element.id());
        return ResponseEntity.created(location).body(element);
    }

    @PutMapping("/{eventId}/elements/{elementId}")
    public ElementView updateElement(@PathVariable long eventId, @PathVariable long elementId,
                                     @RequestBody ElementInput input) {
        return commands.execute(new UpdateCommand(events, eventId, elementId, input));
    }

    @DeleteMapping("/{eventId}/elements/{elementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteElement(@PathVariable long eventId, @PathVariable long elementId) {
        commands.execute(new DeleteCommand(events, eventId, elementId));
    }

    @PatchMapping("/{eventId}/tasks/{taskId}")
    public ElementView updateTaskStatus(@PathVariable long eventId, @PathVariable long taskId,
                                        @RequestBody TaskStatusInput input) {
        return commands.execute(new UpdateTaskStatusCommand(events, eventId, taskId, input.completed()));
    }
}
