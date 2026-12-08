"""Run against a test EventCraft instance on port 8092 with Playwright Chromium installed."""

import os
import unittest
from uuid import uuid4

from playwright.sync_api import expect, sync_playwright


class WriteRecoveryTest(unittest.TestCase):
    def setUp(self):
        playwright = sync_playwright().start()
        self.addCleanup(playwright.stop)
        browser = playwright.chromium.launch(executable_path=os.getenv("CHROMIUM_PATH"))
        self.addCleanup(browser.close)
        self.page = browser.new_page(base_url=os.getenv("EVENTCRAFT_TEST_URL", "http://127.0.0.1:8092"))
        self.writes = []
        self.page.on("request", self.record_write)
        self.name = f"Write recovery {uuid4().hex}"
        self.addCleanup(self.delete_test_events)

    def record_write(self, request):
        if request.method in {"POST", "PUT", "PATCH", "DELETE"}:
            self.writes.append(request.method)

    def delete_test_events(self):
        for event in self.page.request.get("/api/events").json():
            if event["name"].startswith(self.name):
                self.page.request.delete(f"/api/events/{event['id']}")

    def create(self, path, data):
        response = self.page.request.post(path, data=data)
        self.assertEqual(response.status, 201)
        return response.json()["id"]

    def fail_reload(self, pattern):
        pending = True

        def intercept(route):
            nonlocal pending
            if pending and route.request.method == "GET":
                pending = False
                route.abort()
            else:
                route.continue_()

        self.page.route(pattern, intercept)

    def expect_saved_and_retry(self, message):
        expect(self.page.get_by_role("status")).to_contain_text(message)
        expect(self.page.get_by_role("status")).to_contain_text("Could not reload")
        expect(self.page.locator("#event-view")).to_be_hidden()
        expect(self.page.locator("#event-list").get_by_role("button")).to_have_count(0)
        expect(self.page.get_by_role("button", name="New event")).to_be_disabled()
        self.page.get_by_role("button", name="Retry reload").click()
        expect(self.page.get_by_role("button", name="Retry reload")).to_be_hidden()

    def select_event(self):
        self.page.goto("/")
        self.page.get_by_role("button", name=self.name, exact=True).click()
        expect(self.page.locator("#event-title")).to_have_text(self.name)

    def test_task_write_stays_saved_when_summary_reload_fails(self):
        event = self.create("/api/events", {"name": self.name})
        root = f"/api/events/{event}"
        category = self.create(root + "/elements", {"parentId": event, "type": "CATEGORY",
                                                  "data": {"name": "Logistics"}})
        activity = self.create(root + "/elements", {"parentId": category, "type": "ACTIVITY",
                                                  "data": {"name": "Stage"}})
        task = self.create(root + "/elements", {"parentId": activity, "type": "TASK",
                                              "data": {"name": "Check lights"}})
        self.select_event()
        self.fail_reload(f"**{root}/summary")

        checkbox = self.page.get_by_role("checkbox", name="Complete Check lights")
        checkbox.click()
        self.expect_saved_and_retry("Task completed.")
        expect(checkbox).to_be_checked()
        expect(self.page.locator("#task-progress")).to_have_text("100%")
        self.assertEqual(self.writes, ["PATCH"])

        self.page.route(f"**{root}/tasks/{task}", lambda route: route.fulfill(
            status=400, json={"message": "Test write rejected"}), times=1)
        checkbox.click()
        expect(self.page.get_by_role("status")).to_have_text("Test write rejected")
        expect(checkbox).to_be_checked()
        expect(self.page.locator("#task-progress")).to_have_text("100%")

    def test_create_edit_and_delete_recover_without_repeating_writes(self):
        self.page.goto("/")
        expect(self.page.locator("#empty-title")).not_to_have_text("Loading events…")
        self.page.get_by_role("button", name="New event").click()
        dialog = self.page.get_by_role("dialog")
        dialog.get_by_label("Name", exact=True).fill(self.name)
        self.fail_reload("**/api/events")
        dialog.get_by_role("button", name="Save").click()
        expect(dialog).to_be_hidden()
        self.expect_saved_and_retry("Event added.")
        expect(self.page.locator("#event-title")).to_have_text(self.name)
        expect(self.page.get_by_role("button", name=self.name, exact=True)).to_have_count(1)

        self.page.get_by_role("button", name="Edit event").click()
        dialog.get_by_label("Name", exact=True).fill(self.name + " edited")
        self.fail_reload("**/api/events")
        dialog.get_by_role("button", name="Save").click()
        expect(dialog).to_be_hidden()
        self.expect_saved_and_retry("Event updated.")
        expect(self.page.locator("#event-title")).to_have_text(self.name + " edited")

        self.fail_reload("**/api/events")
        self.page.once("dialog", lambda confirm: confirm.accept())
        self.page.get_by_role("button", name="Delete event").click()
        self.expect_saved_and_retry("Event deleted.")
        expect(self.page.get_by_role("button", name=self.name + " edited", exact=True)).to_have_count(0)
        self.assertFalse(any(event["name"].startswith(self.name)
                             for event in self.page.request.get("/api/events").json()))
        self.assertEqual(self.writes, ["POST", "PUT", "DELETE"])


if __name__ == "__main__":
    unittest.main()
