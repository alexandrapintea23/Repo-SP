package com.example.eventcraft.persistence;

import com.example.eventcraft.model.Activity;
import com.example.eventcraft.model.Category;
import com.example.eventcraft.model.Duration;
import com.example.eventcraft.model.Event;
import com.example.eventcraft.model.Expense;
import com.example.eventcraft.model.Note;
import com.example.eventcraft.model.Task;
import com.example.eventcraft.repository.InitializationRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@ConditionalOnProperty(name = "eventcraft.demo.enabled", havingValue = "true", matchIfMissing = true)
public class DemoInitializer implements ApplicationRunner {
    private static final String DEMO_ID = "demo-v1";
    private final EventStore events;
    private final InitializationRepository initialization;

    public DemoInitializer(EventStore events, InitializationRepository initialization) {
        this.events = events;
        this.initialization = initialization;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (initialization.existsById(DEMO_ID)) {
            return;
        }

        Event festival = new Event("Summer Music Festival",
                "An outdoor evening of live music at the Riverside Park. Gates open at 17:00.");
        Category logistics = new Category("Logistics", "Venue setup and guest access");
        Category entertainment = new Category("Entertainment", "Live performances and rehearsals");
        Activity stage = new Activity("Stage setup", "Coordinate the technical crew");
        Activity gates = new Activity("Gate setup", "Set up admission and signage");
        Activity concert = new Activity("Headline concert", "Main stage performance");

        festival.add(logistics);
        festival.add(entertainment);
        logistics.add(stage);
        logistics.add(gates);
        entertainment.add(concert);

        stage.add(new Expense("Equipment rental", new BigDecimal("1500.00")));
        stage.add(new Duration("Assembly", 120));
        stage.add(new Note("Technical crew", "Call the crew before equipment delivery."));
        stage.add(new Task("Install stage lights", true));
        stage.add(new Task("Run sound check", false));
        gates.add(new Expense("Entry signs", new BigDecimal("180.50")));
        gates.add(new Duration("Entry setup", 30));
        gates.add(new Task("Print entry signs", false));
        concert.add(new Expense("Artist fee", new BigDecimal("2500.00")));
        concert.add(new Duration("Performance", 90));
        concert.add(new Note("Backstage access", "Keep two passes at the main gate."));
        concert.add(new Task("Confirm the artists", true));

        events.save(festival);
        // Marcajul ramane salvat chiar daca evenimentul demonstrativ este sters.
        initialization.save(new InitializationMarker(DEMO_ID));
    }
}
