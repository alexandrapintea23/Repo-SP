package com.example.eventcraft.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:eventcraft-api",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eventcraft.demo.enabled=false"
})
@AutoConfigureMockMvc
class EventApiIntegrationTest {
    private static final String EVENTS = "/api/events";
    private final JsonMapper json = JsonMapper.builder().build();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void createsViewsUpdatesAndDeletesTheWholeTree() throws Exception {
        long event = addEvent("Film festival");
        long category = add(event, event, "CATEGORY", """
                {"name":"Logistics","description":"Technical equipment"}
                """);
        long activity = add(event, category, "ACTIVITY", """
                {"name":"Outdoor screening"}
                """);
        long note = add(event, activity, "NOTE", """
                {"name":"Weather plan","text":"Check the forecast"}
                """);
        long expense = add(event, activity, "EXPENSE", """
                {"name":"Projector rental","amount":159.99}
                """);
        long duration = add(event, activity, "DURATION", """
                {"name":"Setup","minutes":45}
                """);
        long task = add(event, activity, "TASK", """
                {"name":"Test projector"}
                """);
        long otherTask = add(event, activity, "TASK", """
                {"name":"Book a projector","completed":true}
                """);

        mvc.perform(get(EVENTS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'Film festival')]").isNotEmpty());
        mvc.perform(get(EVENTS + "/{event}", event))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.children[0].children[0].children.length()").value(5))
                .andExpect(jsonPath("$.children[0].children[0].children[0].text").value("Check the forecast"))
                .andExpect(jsonPath("$.children[0].parent").doesNotExist());
        mvc.perform(get(EVENTS + "/{event}/summary", event))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCost").value(159.99))
                .andExpect(jsonPath("$.totalMinutes").value(45))
                .andExpect(jsonPath("$.categoryCount").value(1))
                .andExpect(jsonPath("$.activityCount").value(1))
                .andExpect(jsonPath("$.categoryCosts[0].categoryId").value((int) category))
                .andExpect(jsonPath("$.categoryCosts[0].cost").value(159.99))
                .andExpect(jsonPath("$.taskCount").value(2))
                .andExpect(jsonPath("$.completedTasks").value(1))
                .andExpect(jsonPath("$.pendingTasks").value(1))
                .andExpect(jsonPath("$.completionPercentage").value(50.0));

        send(put(EVENTS + "/{event}", event), """
                {"name":"Film festival 2027","description":"Outdoor films"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Film festival 2027"));
        update(event, category, """
                {"name":"Venue logistics"}
                """).andExpect(jsonPath("$.name").value("Venue logistics"));
        update(event, activity, """
                {"name":"Night screening"}
                """).andExpect(jsonPath("$.name").value("Night screening"));
        update(event, note, """
                {"name":"Weather plan","text":"Keep a tent available"}
                """).andExpect(jsonPath("$.text").value("Keep a tent available"));
        update(event, expense, """
                {"name":"Projector rental","amount":200.25}
                """).andExpect(jsonPath("$.amount").value(200.25));
        update(event, duration, """
                {"name":"Setup","minutes":30}
                """).andExpect(jsonPath("$.minutes").value(30));
        update(event, task, """
                {"name":"Test screen"}
                """).andExpect(jsonPath("$.name").value("Test screen"));
        send(patch(EVENTS + "/{event}/tasks/{task}", event, task), """
                {"completed":true}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(true));
        mvc.perform(get(EVENTS + "/{event}/summary", event))
                .andExpect(jsonPath("$.totalCost").value(200.25))
                .andExpect(jsonPath("$.totalMinutes").value(30))
                .andExpect(jsonPath("$.completionPercentage").value(100.0));
        send(patch(EVENTS + "/{event}/tasks/{task}", event, task), """
                {"completed":false}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(false));
        mvc.perform(get(EVENTS + "/{event}/summary", event))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completionPercentage").value(50.0));

        mvc.perform(delete(EVENTS + "/{event}/elements/{element}", event, note)).andExpect(status().isNoContent());
        mvc.perform(delete(EVENTS + "/{event}/elements/{element}", event, category)).andExpect(status().isNoContent());
        mvc.perform(get(EVENTS + "/{event}/elements/{element}", event, task)).andExpect(status().isNotFound());
        assertAbsent(List.of(category, activity, note, expense, duration, task, otherTask));
        mvc.perform(get(EVENTS + "/{event}/summary", event))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCost").value(0.0))
                .andExpect(jsonPath("$.completionPercentage").value(0.0));

        long remainingCategory = add(event, event, "CATEGORY", """
                {"name":"Other"}
                """);
        long remainingActivity = add(event, remainingCategory, "ACTIVITY", """
                {"name":"Cleanup"}
                """);
        mvc.perform(delete(EVENTS + "/{event}", event)).andExpect(status().isNoContent());
        mvc.perform(get(EVENTS + "/{event}", event)).andExpect(status().isNotFound());
        assertAbsent(List.of(event, remainingCategory, remainingActivity));
    }

    @Test
    void rejectsInvalidInputAndCrossEventAccess() throws Exception {
        send(post(EVENTS), """
                {"name":"  "}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(containsString("Name")));
        mvc.perform(get(EVENTS + "/999999/summary")).andExpect(status().isNotFound());

        long event = addEvent("First event");
        long otherEvent = addEvent("Second event");
        long category = add(event, event, "CATEGORY", """
                {"name":"Category"}
                """);
        long activity = add(event, category, "ACTIVITY", """
                {"name":"Activity"}
                """);
        long expense = add(event, activity, "EXPENSE", """
                {"name":"Equipment","amount":15}
                """);

        send(post(EVENTS + "/{event}/elements", event), child(event, "ACTIVITY", """
                {"name":"Wrong level"}
                """)).andExpect(status().isBadRequest());
        send(post(EVENTS + "/{event}/elements", otherEvent), child(category, "ACTIVITY", """
                {"name":"Wrong event"}
                """)).andExpect(status().isNotFound());
        send(post(EVENTS + "/{event}/elements", event), child(activity, "TICKET", """
                {"name":"Unknown type"}
                """)).andExpect(status().isBadRequest());
        send(post(EVENTS + "/{event}/elements", event), child(activity, "NOTE", """
                {"name":"Missing note text"}
                """)).andExpect(status().isBadRequest());
        send(post(EVENTS + "/{event}/elements", event), child(activity, "EXPENSE", """
                {"name":"Invalid amount","amount":-1}
                """)).andExpect(status().isBadRequest());
        send(post(EVENTS + "/{event}/elements", event), child(activity, "EXPENSE", """
                {"name":"Excess precision","amount":0.001}
                """)).andExpect(status().isBadRequest());
        send(post(EVENTS + "/{event}/elements", event), child(activity, "DURATION", """
                {"name":"Invalid duration","minutes":-15}
                """)).andExpect(status().isBadRequest());
        send(post(EVENTS + "/{event}/elements", event), child(activity, "DURATION", """
                {"name":"Fractional minutes","minutes":1.5}
                """)).andExpect(status().isBadRequest());
        send(put(EVENTS + "/{event}/elements/{element}", event, expense), """
                {"name":"Invalid update","amount":-30}
                """).andExpect(status().isBadRequest());
        mvc.perform(get(EVENTS + "/{event}/elements/{element}", event, expense))
                .andExpect(jsonPath("$.name").value("Equipment"))
                .andExpect(jsonPath("$.amount").value(15.0));
        send(patch(EVENTS + "/{event}/tasks/{task}", event, expense), """
                {"completed":true}
                """).andExpect(status().isBadRequest());
        mvc.perform(delete(EVENTS + "/{event}/elements/{element}", otherEvent, expense))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsWrongJsonTypesWithoutSavingChanges() throws Exception {
        rejectJson(post(EVENTS), """
                {"name":123}
                """);
        rejectJson(post(EVENTS), """
                {"name":"Event","description":false}
                """);

        long event = addEvent("Strict JSON event");
        long category = add(event, event, "CATEGORY", """
                {"name":"Production"}
                """);
        long activity = add(event, category, "ACTIVITY", """
                {"name":"Stage"}
                """);
        long task = add(event, activity, "TASK", """
                {"name":"Test lights","completed":false}
                """);

        var children = post(EVENTS + "/{event}/elements", event);
        rejectJson(children, """
                {"parentId":"%d","type":"CATEGORY","data":{"name":"Quoted parent ID"}}
                """.formatted(event));
        rejectJson(children, """
                {"parentId":%d,"type":1,"data":{"name":"Numeric category"}}
                """.formatted(event));
        rejectJson(children, """
                {"parentId":%d,"type":"1","data":{"name":"Quoted numeric category"}}
                """.formatted(event));
        rejectJson(children, child(activity, "NOTE", """
                {"name":"Note","text":1.5}
                """));
        rejectJson(children, child(activity, "DURATION", """
                {"name":"Duration","minutes":"12"}
                """));
        rejectJson(children, child(activity, "EXPENSE", """
                {"name":"Cost","amount":"12.50"}
                """));
        rejectJson(children, child(activity, "TASK", """
                {"name":"Task","completed":"true"}
                """));
        rejectJson(put(EVENTS + "/{event}", event), """
                {"name":true}
                """);
        rejectJson(patch(EVENTS + "/{event}/tasks/{task}", event, task), """
                {"completed":1}
                """);
        rejectJson(patch(EVENTS + "/{event}/tasks/{task}", event, task), """
                {"completed":"true"}
                """);

        mvc.perform(get(EVENTS + "/{event}", event))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Strict JSON event"))
                .andExpect(jsonPath("$.children.length()").value(1))
                .andExpect(jsonPath("$.children[0].children[0].children.length()").value(1));
        mvc.perform(get(EVENTS + "/{event}/elements/{element}", event, task))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(false));
    }

    private void rejectJson(MockHttpServletRequestBuilder request, String payload) throws Exception {
        send(request, payload).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Invalid JSON")));
    }

    @Test
    void servesStaticInterface() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("EventCraft")));
        mvc.perform(get("/style.css")).andExpect(status().isOk());
        mvc.perform(get("/script.js")).andExpect(status().isOk());
    }

    private long addEvent(String name) throws Exception {
        String body = send(post(EVENTS), json.writeValueAsString(java.util.Map.of("name", name)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private long add(long event, long parent, String type, String payload) throws Exception {
        String body = send(post(EVENTS + "/{event}/elements", event), child(parent, type, payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(EVENTS + "/" + event + "/elements/")))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private String child(long parent, String type, String payload) {
        return """
                {"parentId":%d,"type":"%s","data":%s}
                """.formatted(parent, type, payload);
    }

    private ResultActions update(long event, long element, String payload) throws Exception {
        return send(put(EVENTS + "/{event}/elements/{element}", event, element), payload)
                .andExpect(status().isOk());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String payload) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(payload));
    }

    private void assertAbsent(List<Long> ids) {
        int count = jdbc.sql("select count(*) from eventcraft_elements where id in (:ids)")
                .param("ids", ids).query(Integer.class).single();
        assertEquals(0, count);
    }
}
