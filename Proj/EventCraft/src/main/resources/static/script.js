"use strict";

const byId = id => document.getElementById(id);
const api = "/api/events";
const currency = new Intl.NumberFormat("en-GB", { style: "currency", currency: "RON" });
const number = new Intl.NumberFormat("en-GB");
const labels = {
    EVENT: "Event",
    CATEGORY: "Category",
    ACTIVITY: "Activity",
    NOTE: "Note",
    EXPENSE: "Expense",
    DURATION: "Duration",
    TASK: "Task"
};
const compositeTypes = new Set(["EVENT", "CATEGORY", "ACTIVITY"]);
const state = { event: null, expanded: new Set(), busy: false, editor: null };

async function request(path, method = "GET", data) {
    const options = { method };
    if (data !== undefined) {
        options.headers = { "Content-Type": "application/json" };
        options.body = JSON.stringify(data);
    }
    const response = await fetch(api + path, options);
    if (!response.ok) {
        const error = await response.json().catch(() => null);
        throw new Error(error?.message || `Request failed (HTTP ${response.status}).`);
    }
    return response.status === 204 ? null : response.json();
}

function element(tag, className = "", text) {
    const node = document.createElement(tag);
    if (className) {
        node.className = className;
    }
    if (text !== undefined) {
        node.textContent = text;
    }
    return node;
}

function button(label, type, onClick) {
    const item = element("button", `button ${type}`, label);
    item.type = "button";
    item.addEventListener("click", onClick);
    return item;
}

function announce(message, error = false) {
    const status = byId("status");
    status.textContent = message;
    status.classList.toggle("error", error);
}

async function run(action, onError = error => announce(error.message, true)) {
    if (state.busy) {
        return;
    }
    state.busy = true;
    try {
        await action();
    } catch (error) {
        onError(error);
    } finally {
        state.busy = false;
    }
}

async function refresh(preferredId = state.event?.id) {
    const events = await request("");
    const id = events.some(event => event.id === preferredId) ? preferredId : events[0]?.id;
    let [event, summary] = [null, null];
    if (id !== undefined) {
        [event, summary] = await Promise.all([request(`/${id}`), request(`/${id}/summary`)]);
    }
    if (id !== state.event?.id) {
        state.expanded.clear();
        const category = event?.children[0];
        if (category) {
            state.expanded.add(category.id);
            if (category.children[0]) {
                state.expanded.add(category.children[0].id);
            }
        }
    }

    state.event = event;
    renderEventList(events);
    byId("empty-view").hidden = Boolean(event);
    byId("event-view").hidden = !event;
    if (!event) {
        byId("empty-title").textContent = "No events yet";
        byId("empty-description").textContent = "Choose New event to start planning.";
        return;
    }
    byId("event-title").textContent = event.name;
    byId("event-description").textContent = event.description;
    renderSummary(summary);
    const nodes = event.children.map(renderNode);
    byId("tree").replaceChildren(...(nodes.length ? nodes
        : [element("p", "empty-hint", "Add a category to organize your activities.")]));
}

async function refreshAfterWrite(message, preferredId = state.event?.id) {
    const retry = byId("retry-reload");
    try {
        await refresh(preferredId);
        retry.hidden = true;
        retry.onclick = null;
        byId("event-count").hidden = false;
        byId("new-event").disabled = false;
        announce(message);
    } catch (error) {
        byId("event-view").hidden = true;
        byId("event-list").replaceChildren();
        byId("event-count").hidden = true;
        byId("new-event").disabled = true;
        byId("empty-view").hidden = false;
        byId("empty-title").textContent = "Could not reload events";
        byId("empty-description").textContent = "Your change was saved. Retry to load the updated data.";
        retry.hidden = false;
        retry.onclick = () => run(() => refreshAfterWrite(message, preferredId));
        announce(`${message} Could not reload events: ${error.message}`, true);
    }
}

function renderEventList(events) {
    byId("event-count").textContent = number.format(events.length);
    const buttons = events.map(event => {
        const item = element("button", "event-choice", event.name);
        item.type = "button";
        item.setAttribute("aria-current", String(event.id === state.event?.id));
        item.addEventListener("click", () => run(async () => {
            await refresh(event.id);
            announce("");
        }));
        return item;
    });
    byId("event-list").replaceChildren(...buttons);
}

function renderSummary(summary) {
    byId("total-cost").textContent = currency.format(summary.totalCost);
    byId("total-duration").textContent = number.format(summary.totalMinutes);
    byId("total-activities").textContent = number.format(summary.activityCount);
    const categoryLabel = summary.categoryCount === 1 ? "category" : "categories";
    byId("total-categories").textContent = `${number.format(summary.categoryCount)} ${categoryLabel}`;
    byId("task-progress").textContent = `${number.format(summary.completionPercentage)}%`;
    byId("progress-bar").value = summary.completionPercentage;
    byId("task-count").textContent =
        `${summary.completedTasks}/${summary.taskCount} done · ${summary.pendingTasks} pending`;

    const items = summary.categoryCosts.map(category => {
        const row = element("li");
        row.append(element("span", "", category.name), element("strong", "", currency.format(category.cost)));
        return row;
    });
    byId("category-costs").replaceChildren(...(items.length ? items
        : [element("li", "empty-hint", "No categories yet.")]));
}

function renderNode(node) {
    return compositeTypes.has(node.type) ? renderBranch(node) : renderLeaf(node);
}

function badge(node) {
    return element("span", `badge ${node.type.toLowerCase()}`, labels[node.type]);
}

function nodeActions(node) {
    const actions = element("div", "actions");
    const edit = button("Edit", "subtle", () => openEditor({ node }));
    const remove = button("Delete", "danger", () => deleteNode(node));
    edit.setAttribute("aria-label", `Edit ${node.name}`);
    remove.setAttribute("aria-label", `Delete ${node.name}`);
    actions.append(edit, remove);
    return actions;
}

function renderBranch(node) {
    const branch = element("details", `branch ${node.type.toLowerCase()}`);
    branch.dataset.nodeId = node.id;
    branch.open = state.expanded.has(node.id);
    branch.addEventListener("toggle", () => {
        if (!branch.isConnected) {
            return;
        }
        if (branch.open) {
            state.expanded.add(node.id);
        } else {
            state.expanded.delete(node.id);
        }
    });

    const title = element("summary");
    title.append(badge(node), element("span", "node-name", node.name));

    const body = element("div", "branch-body");
    if (node.description) {
        body.append(element("p", "node-description", node.description));
    }
    const actions = nodeActions(node);
    const isCategory = node.type === "CATEGORY";
    actions.prepend(button(isCategory ? "+ Activity" : "+ Element", "subtle", () =>
        openEditor({ parent: node, fixedType: isCategory ? "ACTIVITY" : null })));
    body.append(actions);
    if (node.children.length) {
        body.append(...node.children.map(renderNode));
    } else {
        body.append(element("p", "empty-hint", isCategory ? "No activities yet." : "No elements yet."));
    }
    branch.append(title, body);
    return branch;
}

function renderLeaf(node) {
    const row = element("div", "leaf");
    row.dataset.nodeId = node.id;
    const content = element("div", "leaf-content");
    const title = element("div", "leaf-title");
    if (node.type === "TASK") {
        const checkbox = element("input", "task-toggle");
        checkbox.type = "checkbox";
        checkbox.checked = node.completed;
        checkbox.setAttribute("aria-label", `Complete ${node.name}`);
        checkbox.addEventListener("change", () => toggleTask(node, checkbox));
        title.append(checkbox);
    }
    title.append(badge(node), element("span", "node-name", node.name));
    content.append(title);
    if (node.type === "NOTE") {
        content.append(element("p", "node-description", node.text));
    } else if (node.type === "EXPENSE") {
        content.append(element("p", "node-description", currency.format(node.amount)));
    } else if (node.type === "DURATION") {
        content.append(element("p", "node-description", `${number.format(node.minutes)} min`));
    }
    row.append(content, nodeActions(node));
    return row;
}

const form = byId("element-form");
const dialog = byId("editor");
const typeSelect = byId("element-type");
const nameInput = byId("element-name");
const description = byId("element-description");
const noteText = byId("element-text");
const amount = byId("element-amount");
const minutes = byId("element-minutes");
const completed = byId("element-completed");

function editorType() {
    return state.editor.node?.type ?? state.editor.fixedType ?? typeSelect.value;
}

function syncEditorFields() {
    const type = editorType();
    byId("description-field").hidden = !compositeTypes.has(type);
    byId("note-field").hidden = type !== "NOTE";
    byId("expense-field").hidden = type !== "EXPENSE";
    byId("duration-field").hidden = type !== "DURATION";
    byId("task-field").hidden = type !== "TASK";
    description.disabled = !compositeTypes.has(type);
    noteText.disabled = type !== "NOTE";
    amount.disabled = type !== "EXPENSE";
    minutes.disabled = type !== "DURATION";
    completed.disabled = type !== "TASK";
    noteText.required = !noteText.disabled;
    amount.required = !amount.disabled;
    minutes.required = !minutes.disabled;
}

function openEditor({ node = null, parent = null, fixedType = null }) {
    if (state.busy) {
        return;
    }
    state.editor = { node, parent, fixedType };
    form.reset();
    const type = editorType();
    byId("editor-title").textContent = node ? `Edit ${labels[type].toLowerCase()}`
        : `Add ${fixedType ? labels[type].toLowerCase() : "element"}`;
    byId("editor-error").textContent = "";
    byId("type-field").hidden = Boolean(node || fixedType);
    if (node) {
        nameInput.value = node.name;
        description.value = node.description;
        noteText.value = node.text ?? "";
        amount.value = node.amount ?? "";
        minutes.value = node.minutes ?? "";
        completed.checked = Boolean(node.completed);
    }
    syncEditorFields();
    dialog.showModal();
    nameInput.focus();
}

function editorData(type) {
    const data = { name: nameInput.value.trim() };
    if (compositeTypes.has(type)) {
        data.description = description.value.trim();
    } else if (type === "NOTE") {
        data.text = noteText.value.trim();
    } else if (type === "EXPENSE") {
        data.amount = amount.valueAsNumber;
    } else if (type === "DURATION") {
        data.minutes = minutes.valueAsNumber;
    } else if (type === "TASK") {
        data.completed = completed.checked;
    }
    return data;
}

function elementPath(node) {
    return node.type === "EVENT" ? `/${node.id}` : `/${state.event.id}/elements/${node.id}`;
}

form.addEventListener("submit", event => {
    event.preventDefault();
    run(async () => {
        const { node, parent } = state.editor;
        const type = editorType();
        const data = editorData(type);
        byId("editor-error").textContent = "";
        byId("save-element").disabled = true;
        byId("cancel-editor").disabled = true;
        let saved;
        try {
            if (node) {
                saved = await request(elementPath(node), "PUT", data);
            } else if (type === "EVENT") {
                saved = await request("", "POST", data);
            } else {
                saved = await request(`/${state.event.id}/elements`, "POST", { parentId: parent.id, type, data });
                state.expanded.add(parent.id);
                if (compositeTypes.has(type)) {
                    state.expanded.add(saved.id);
                }
            }
            await refreshAfterWrite(`${labels[type]} ${node ? "updated" : "added"}.`,
                type === "EVENT" ? saved.id : state.event.id);
        } finally {
            byId("save-element").disabled = false;
            byId("cancel-editor").disabled = false;
            if (saved) {
                dialog.close();
            }
        }
    }, error => {
        byId("editor-error").textContent = error.message;
    });
});

function deleteNode(node) {
    const warning = compositeTypes.has(node.type) ? " This also deletes its children." : "";
    if (state.busy || !window.confirm(`Delete “${node.name}”?${warning}`)) {
        return;
    }
    run(async () => {
        await request(elementPath(node), "DELETE");
        state.expanded.delete(node.id);
        await refreshAfterWrite(`${labels[node.type]} deleted.`);
    });
}

function toggleTask(node, checkbox) {
    if (state.busy) {
        checkbox.checked = node.completed;
        return;
    }
    run(async () => {
        checkbox.disabled = true;
        try {
            const saved = await request(`/${state.event.id}/tasks/${node.id}`, "PATCH", { completed: checkbox.checked });
            await refreshAfterWrite(saved.completed ? "Task completed." : "Task reopened.");
        } finally {
            checkbox.disabled = false;
        }
    }, error => {
        checkbox.checked = node.completed;
        announce(error.message, true);
    });
}

byId("new-event").addEventListener("click", () => openEditor({ fixedType: "EVENT" }));
byId("edit-event").addEventListener("click", () => openEditor({ node: state.event }));
byId("delete-event").addEventListener("click", () => deleteNode(state.event));
byId("add-category").addEventListener("click", () => openEditor({ parent: state.event, fixedType: "CATEGORY" }));
byId("cancel-editor").addEventListener("click", () => dialog.close());
dialog.addEventListener("cancel", event => {
    if (state.busy) {
        event.preventDefault();
    }
});
typeSelect.addEventListener("change", syncEditorFields);

run(() => refresh(), error => {
    byId("empty-title").textContent = "Could not load events";
    byId("empty-description").textContent = "Reload the page to try again.";
    announce(error.message, true);
});
