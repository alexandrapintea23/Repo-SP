package com.example.eventcraft.service;

import com.example.eventcraft.dto.ElementInput;
import com.example.eventcraft.dto.ElementView;
import com.example.eventcraft.dto.EventListItem;
import com.example.eventcraft.dto.EventSummary;
import com.example.eventcraft.exception.MissingElementException;
import com.example.eventcraft.model.Activity;
import com.example.eventcraft.model.Category;
import com.example.eventcraft.model.Duration;
import com.example.eventcraft.model.Element;
import com.example.eventcraft.model.Event;
import com.example.eventcraft.model.Expense;
import com.example.eventcraft.model.NodeType;
import com.example.eventcraft.model.Note;
import com.example.eventcraft.model.Task;
import com.example.eventcraft.persistence.EventStore;
import com.example.eventcraft.visitor.SummaryVisitor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class EventService {
    private final EventStore events;

    public EventService(EventStore events) {
        this.events = events;
    }

    public List<EventListItem> listEvents() {
        return events.findEvents().stream().map(EventListItem::from).toList();
    }

    public ElementView getEvent(long eventId) {
        return ElementView.from(readEvent(eventId));
    }

    public EventSummary getSummary(long eventId) {
        SummaryVisitor visitor = new SummaryVisitor();
        readEvent(eventId).accept(visitor);
        return visitor.result();
    }

    public ElementView getElement(long eventId, long elementId) {
        return ElementView.from(requireDescendant(readEvent(eventId), elementId));
    }

    @Transactional
    public ElementView createEvent(ElementInput input) {
        validateFields(NodeType.EVENT, input);
        Event event = new Event(input.name(), input.description());
        return ElementView.from(events.save(event));
    }

    @Transactional
    public ElementView addElement(long eventId, Long parentId, NodeType type, ElementInput input) {
        if (parentId == null || type == null || type == NodeType.EVENT) {
            throw new IllegalArgumentException("A parent ID and a non-event element type are required.");
        }
        validateFields(type, input);
        Event event = lockEvent(eventId);
        Element parent = eventId == parentId ? event : requireDescendant(event, parentId);
        Element child = switch (type) {
            case CATEGORY -> new Category(input.name(), input.description());
            case ACTIVITY -> new Activity(input.name(), input.description());
            case NOTE -> new Note(input.name(), input.text());
            case EXPENSE -> new Expense(input.name(), input.amount());
            case DURATION -> new Duration(input.name(), input.minutes());
            case TASK -> new Task(input.name(), Boolean.TRUE.equals(input.completed()));
            case EVENT -> throw new IllegalArgumentException("Use the events endpoint to create an event.");
        };
        parent.add(child);
        return ElementView.from(events.save(child));
    }

    @Transactional
    public ElementView updateEvent(long eventId, ElementInput input) {
        return update(lockEvent(eventId), input);
    }

    @Transactional
    public ElementView updateElement(long eventId, long elementId, ElementInput input) {
        return update(requireDescendant(lockEvent(eventId), elementId), input);
    }

    @Transactional
    public ElementView updateTaskStatus(long eventId, long taskId, Boolean completed) {
        if (completed == null) {
            throw new IllegalArgumentException("The completed field is required.");
        }
        Element element = requireDescendant(lockEvent(eventId), taskId);
        if (!(element instanceof Task task)) {
            throw new IllegalArgumentException("Only tasks have a completion status.");
        }
        task.setCompleted(completed);
        return ElementView.from(task);
    }

    @Transactional
    public void deleteEvent(long eventId) {
        events.delete(lockEvent(eventId));
    }

    @Transactional
    public void deleteElement(long eventId, long elementId) {
        Element child = requireDescendant(lockEvent(eventId), elementId);
        child.getParent().remove(child);
    }

    private Event readEvent(long eventId) {
        return events.findEvent(eventId).orElseThrow(() -> missingEvent(eventId));
    }

    // Blocam radacina inaintea oricarei scrieri in arborele aceluiasi eveniment.
    private Event lockEvent(long eventId) {
        return events.lockEvent(eventId).orElseThrow(() -> missingEvent(eventId));
    }

    private MissingElementException missingEvent(long eventId) {
        return new MissingElementException("Event " + eventId + " was not found.");
    }

    private Element requireDescendant(Event event, long id) {
        for (Element child : event.children()) {
            Element match = findInTree(child, id);
            if (match != null) {
                return match;
            }
        }
        throw new MissingElementException("Element " + id + " was not found in event " + event.getId() + ".");
    }

    private Element findInTree(Element element, long id) {
        if (element.getId() == id) {
            return element;
        }
        for (Element child : element.children()) {
            Element match = findInTree(child, id);
            if (match != null) {
                return match;
            }
        }
        return null;
    }

    private ElementView update(Element element, ElementInput input) {
        validateFields(element.type(), input);
        element.rename(input.name(), input.description());
        switch (element.type()) {
            case NOTE -> ((Note) element).setText(input.text());
            case EXPENSE -> ((Expense) element).setAmount(input.amount());
            case DURATION -> ((Duration) element).setMinutes(input.minutes());
            case TASK -> {
                if (input.completed() != null) {
                    ((Task) element).setCompleted(input.completed());
                }
            }
            case EVENT, CATEGORY, ACTIVITY -> { }
        }
        return ElementView.from(element);
    }

    private void validateFields(NodeType type, ElementInput input) {
        if (input == null) {
            throw new IllegalArgumentException("Element data is required.");
        }
        boolean composite = type == NodeType.EVENT || type == NodeType.CATEGORY || type == NodeType.ACTIVITY;
        if ((input.description() != null && !composite)
                || (input.text() != null && type != NodeType.NOTE)
                || (input.amount() != null && type != NodeType.EXPENSE)
                || (input.minutes() != null && type != NodeType.DURATION)
                || (input.completed() != null && type != NodeType.TASK)) {
            throw new IllegalArgumentException("The request contains fields that do not apply to " + type + ".");
        }
    }
}
