package org.vaadin.example;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks what {@code DetachEvent.getUI()} and {@code getSession()} return in
 * a real browser session (vaadin/flow#20685).
 * <p>
 * Run with {@code mvn verify -Pit}: the profile starts the app on port 8080.
 * Another base URL: {@code -Dit.base.url=http://localhost:9090/}.
 */
class DetachEventUiIT {

    private static final String BASE_URL = System.getProperty("it.base.url",
            "http://localhost:8080/");
    private static final String OK = ": getUI=ok getSession=ok";
    private static final String THROWS = ": getUI=exception getSession=exception";
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private static Playwright playwright;
    private static Browser browser;
    private final String run = UUID.randomUUID().toString();
    private Page page;

    @BeforeAll
    static void openBrowser() {
        playwright = Playwright.create();
        browser = playwright.chromium().launch();
    }

    @AfterAll
    static void closeBrowser() {
        playwright.close();
    }

    @BeforeEach
    void openPage() {
        page = browser.newContext().newPage();
        page.setDefaultTimeout(15_000);
    }

    @AfterEach
    void closePage() {
        page.context().close();
    }

    // The code of the issue

    @Test
    void issue_dialogClose_refresh() throws Exception {
        open(DetachCase.ISSUE_DIALOG_CLOSE);
        page.reload();
        assertResults("dialog hook: ok");
    }

    @Test
    void issue_dialogClose_navigate() throws Exception {
        open(DetachCase.ISSUE_DIALOG_CLOSE);
        navigateAway();
        assertResults("dialog hook: ok");
    }

    // A listener removes a component during the same detach

    @Test
    void dialogRemoved_refresh() throws Exception {
        open(DetachCase.DIALOG_REMOVE);
        page.reload();
        assertResults("inner" + OK, "dialog" + OK);
    }

    @Test
    void dialogRemoved_navigate() throws Exception {
        open(DetachCase.DIALOG_REMOVE);
        navigateAway();
        assertResults("inner" + OK, "dialog" + OK);
    }

    @Test
    void dialogRemoved_sessionInvalidated() throws Exception {
        open(DetachCase.DIALOG_REMOVE);
        click("invalidate");
        assertResults("inner" + OK, "dialog" + OK);
    }

    @Test
    void modalDialogRemoved_refresh() throws Exception {
        open(DetachCase.MODAL_DIALOG_REMOVE);
        page.reload();
        assertResults("inner" + OK, "dialog" + OK);
    }

    @Test
    void notification_refresh() throws Exception {
        open(DetachCase.NOTIFICATION);
        page.reload();
        assertResults("content" + OK, "notification" + OK);
    }

    @Test
    void siblingRemoved_pageStaysOpen() throws Exception {
        open(DetachCase.SIBLING_REMOVED);
        click("remove");
        assertResults("inner" + OK, "box" + OK);
        assertPageWorks();
    }

    @Test
    void componentRemovesItself_pageStaysOpen() throws Exception {
        open(DetachCase.REMOVES_ITSELF);
        click("remove");
        assertResults("box" + OK);
        assertPageWorks();
    }

    // Controls: same result with and without the fix

    @Test
    void control_plainDetach() throws Exception {
        open(DetachCase.PLAIN);
        click("remove");
        assertResults("inner" + OK, "box" + OK);
        assertPageWorks();
    }

    @Test
    void control_plainDetach_refresh() throws Exception {
        open(DetachCase.PLAIN);
        page.reload();
        assertResults("inner" + OK, "box" + OK, "ui" + OK);
    }

    @Test
    void control_dialogClosedByUser() throws Exception {
        open(DetachCase.DIALOG_CLOSED_BY_USER);
        click("close");
        assertResults("inner" + OK, "dialog" + OK);
        assertPageWorks();
    }

    /**
     * Flow fires no second attach event here, because the move happens before
     * the detach event of the moved component.
     */
    @Test
    void control_movedToLiveParent() throws Exception {
        open(DetachCase.MOVED_TO_LIVE_PARENT);
        assertResults("box attach" + OK);
        click("remove");
        assertResults("box attach" + OK, "box" + OK);
        page.waitForSelector("#live #moved");
        assertPageWorks();
    }

    /** The refresh moves the dialog to a new UI, which the event must return. */
    @Test
    void control_preserveOnRefresh() throws Exception {
        page.navigate(BASE_URL + "preserved/" + run);
        click("open");
        page.waitForSelector("#inner");
        page.reload();
        page.waitForSelector("#inner");
        int before = results().size();
        click("remove");
        waitForState("#inner", WaitForSelectorState.DETACHED);
        List<String> results = results();
        assertEquals(List.of("inner" + OK),
                results.subList(before, results.size()));
        assertEquals(List.of("inner" + OK),
                results.stream().distinct().toList());
    }

    // Behavior change of the fix: a stored DetachEvent still has the UI

    @Test
    void storedEvents_readAfterDetach() throws Exception {
        open(DetachCase.STORED_EVENTS);
        click("remove");
        click("read");
        assertResults("stored attach" + THROWS, "stored detach" + OK);
        assertPageWorks();
    }

    private void open(DetachCase detachCase) {
        page.navigate(BASE_URL + "case/" + detachCase + "/" + run);
        click("open");
        page.waitForSelector("#ready");
    }

    private void navigateAway() {
        click("navigate");
        page.waitForSelector("#other");
    }

    private void click(String id) {
        waitForState("#" + id, WaitForSelectorState.ATTACHED);
        page.evaluate("id => document.getElementById(id).click()", id);
    }

    private void waitForState(String selector, WaitForSelectorState state) {
        page.waitForSelector(selector,
                new Page.WaitForSelectorOptions().setState(state));
    }

    private void assertPageWorks() {
        String clicks = page.textContent("#clicks");
        click("ping");
        page.waitForFunction(
                "before => document.getElementById('clicks').textContent !== before",
                clicks);
    }

    /** The order of the lines is not part of the check. */
    private void assertResults(String... expected) throws Exception {
        long end = System.nanoTime() + 10_000_000_000L;
        while (results().size() < expected.length && System.nanoTime() < end) {
            Thread.sleep(100);
        }
        // Leaves time for a line that should not be there
        Thread.sleep(500);
        assertEquals(Stream.of(expected).sorted().toList(),
                results().stream().sorted().toList());
    }

    private List<String> results() throws Exception {
        return HTTP.send(
                HttpRequest.newBuilder(
                        URI.create(BASE_URL + "results?run=" + run)).build(),
                HttpResponse.BodyHandlers.ofString()).body().lines().toList();
    }
}
