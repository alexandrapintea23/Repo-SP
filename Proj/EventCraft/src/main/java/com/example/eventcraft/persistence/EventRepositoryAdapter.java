package com.example.eventcraft.persistence;

import com.example.eventcraft.model.Element;
import com.example.eventcraft.model.Event;
import com.example.eventcraft.repository.ElementRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class EventRepositoryAdapter implements EventStore {
    private final ElementRepository repository;

    public EventRepositoryAdapter(ElementRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Event> findEvents() {
        return repository.findEvents();
    }

    @Override
    public Optional<Event> findEvent(long id) {
        return repository.findEvent(id);
    }

    @Override
    public Optional<Event> lockEvent(long id) {
        return repository.lockEvent(id);
    }

    @Override
    public <T extends Element> T save(T element) {
        return repository.save(element);
    }

    @Override
    public void delete(Event event) {
        repository.delete(event);
    }
}
