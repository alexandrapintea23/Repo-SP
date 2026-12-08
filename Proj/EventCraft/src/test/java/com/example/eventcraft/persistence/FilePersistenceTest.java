package com.example.eventcraft.persistence;

import com.example.eventcraft.EventCraftApplication;
import com.example.eventcraft.dto.ElementInput;
import com.example.eventcraft.dto.EventSummary;
import com.example.eventcraft.model.NodeType;
import com.example.eventcraft.service.EventService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilePersistenceTest {
    @TempDir
    Path directory;

    @Test
    void preservesDataAndNeverRecreatesDeletedDemo() {
        long eventId;
        long demoId;
        long taskId;
        try (var context = start()) {
            EventService events = context.getBean(EventService.class);
            assertEquals(1, events.listEvents().size());
            demoId = events.listEvents().get(0).id();
            assertEquals("Summer Music Festival", events.listEvents().get(0).name());

            eventId = events.createEvent(details("Saved event")).id();
            long category = events.addElement(eventId, eventId, NodeType.CATEGORY, details("Logistics")).id();
            long activity = events.addElement(eventId, category, NodeType.ACTIVITY, details("Stage")).id();
            events.addElement(eventId, activity, NodeType.EXPENSE,
                    new ElementInput("Rental", null, null, new BigDecimal("19.75"), null, null));
            taskId = events.addElement(eventId, activity, NodeType.TASK, details("Book rental")).id();
            events.updateTaskStatus(eventId, taskId, true);
        }
        assertTrue(Files.exists(directory.resolve("eventcraft.mv.db")));

        try (var context = start()) {
            EventService events = context.getBean(EventService.class);
            assertEquals(2, events.listEvents().size());
            assertEquals("Saved event", events.getEvent(eventId).name());
            assertTrue(events.getElement(eventId, taskId).completed());
            EventSummary summary = events.getSummary(eventId);
            assertEquals(new BigDecimal("19.75"), summary.totalCost());
            assertEquals(new BigDecimal("100.00"), summary.completionPercentage());
            events.deleteEvent(demoId);
        }

        try (var context = start()) {
            EventService events = context.getBean(EventService.class);
            assertEquals(1, events.listEvents().size());
            assertEquals(eventId, events.listEvents().get(0).id());
        }
    }

    private ElementInput details(String name) {
        return new ElementInput(name, null, null, null, null, null);
    }

    private ConfigurableApplicationContext start() {
        String file = directory.resolve("eventcraft").toAbsolutePath().toString().replace('\\', '/');
        return new SpringApplicationBuilder(EventCraftApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=jdbc:h2:file:" + file,
                        "--spring.main.banner-mode=off", "--logging.level.root=WARN");
    }
}
