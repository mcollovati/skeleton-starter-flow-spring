package org.vaadin.example;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.PlaywrightException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Checks that the UI recovers when a push message is lost, with and without a
 * client message that waits for its reply (vaadin/flow#28174).
 * <p>
 * Run with {@code mvn verify -Pit}: the profile starts the app on port 8080.
 * Another base URL: {@code -Dit.base.url=http://localhost:9090/}.
 */
@Execution(ExecutionMode.CONCURRENT)
class LostPushIT {

    /**
     * Room for several rounds of the client's 5 second timeout, so a slow
     * recovery is not reported as a hang.
     */
    private static final double TIMEOUT_MS = 30_000;

    // One per test: Playwright is not thread safe and the tests run in parallel
    private Playwright playwright;
    private Browser browser;
    private Page page;
    private String name;

    @BeforeEach
    void openBrowser(TestInfo info) {
        name = info.getDisplayName();
        playwright = Playwright.create();
        browser = playwright.chromium().launch();
        page = browser.newPage();
    }

    @AfterEach
    void closeBrowser() {
        System.out.println(name + "\n" + log());
        playwright.close();
    }

    // Controls

    @Test
    void websocket_nothingLost() {
        open("");
        waitForCounter(6);
        click();
        assertRecovered(1);
    }

    @Test
    void websocket_pushLost_noClick() {
        open("?lose=push");
        waitForLostPush();
        assertRecovered(0);
    }

    @Test
    void websocketXhr_pushLost_clickPending() {
        open("?lose=push&transport=WEBSOCKET_XHR");
        waitForLostPush();
        click();
        assertRecovered(1);
    }

    // vaadin/flow#28174

    /** The server has processed the click, but its response is out of order. */
    @Test
    void websocket_pushLost_clickPending() {
        open("?lose=push");
        waitForLostPush();
        click();
        assertRecovered(1);
    }

    /** The click does not reach the server: it must be sent again. */
    @Test
    void websocket_pushAndClickLost() {
        open("?lose=push,click");
        waitForLostPush();
        click();
        assertRecovered(1);
    }

    /** Only later push messages tell that the server processed the click. */
    @Test
    void websocket_pushAndResponseLost() {
        open("?lose=push,response");
        waitForLostPush();
        click();
        assertRecovered(1);
    }

    private void open(String query) {
        page.navigate(System.getProperty("it.base.url",
                "http://localhost:8080/") + query);
        waitForCounter(1);
    }

    private void click() {
        page.evaluate("() => document.getElementById('click').click()");
    }

    private void waitForLostPush() {
        waitFor("() => window.lossyPush.pushLost", null,
                "no push message was lost");
    }

    /**
     * The counter goes on, the clicks so far are counted exactly once, and a
     * new click works.
     */
    private void assertRecovered(int expectedClicks) {
        waitForCounter(number("counter") + 10);
        assertEquals(expectedClicks, number("clicks"),
                "clicks counted on the server\n" + log());
        click();
        waitFor("expected => Number(document.getElementById('clicks')"
                + ".textContent) === expected", expectedClicks + 1,
                "a click after the recovery is not processed");
        waitForCounter(number("counter") + 4);
    }

    private void waitForCounter(int target) {
        waitFor("target => Number(document.getElementById('counter')"
                + "?.textContent) >= target", target,
                "the pushed counter did not reach " + target);
    }

    private void waitFor(String condition, Object argument, String problem) {
        try {
            page.waitForFunction(condition, argument,
                    new Page.WaitForFunctionOptions().setTimeout(TIMEOUT_MS));
        } catch (PlaywrightException e) {
            fail(problem + " (counter " + number("counter") + ", clicks "
                    + number("clicks") + ", connection state "
                    + page.evaluate(
                            "() => window.Vaadin?.connectionState?.state")
                    + ")\n" + log(), e);
        }
    }

    private int number(String id) {
        return ((Number) page.evaluate(
                "id => Number(document.getElementById(id)?.textContent ?? -1)",
                id)).intValue();
    }

    private String log() {
        return (String) page.evaluate("() => window.lossyPush.log.join('\\n')");
    }
}
