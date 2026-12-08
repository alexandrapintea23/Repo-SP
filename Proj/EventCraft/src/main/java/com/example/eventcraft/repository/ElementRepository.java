package com.example.eventcraft.repository;

import com.example.eventcraft.model.Element;
import com.example.eventcraft.model.Event;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ElementRepository extends JpaRepository<Element, Long> {
    @Query("select e from CraftEvent e order by e.id")
    List<Event> findEvents();

    @Query("select e from CraftEvent e where e.id = :id")
    Optional<Event> findEvent(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CraftEvent e where e.id = :id")
    Optional<Event> lockEvent(long id);
}
