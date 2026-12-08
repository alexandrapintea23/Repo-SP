package com.example.eventcraft.persistence;

import com.example.eventcraft.model.Element;
import com.example.eventcraft.model.Event;

import java.util.List;
import java.util.Optional;

public interface EventStore {
    List<Event> findEvents();
    Optional<Event> findEvent(long id);
    Optional<Event> lockEvent(long id);
    <T extends Element> T save(T element);
    void delete(Event event);
}
