package org.vaadin.example;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Makes violations in a real browser and checks what the server logs
 * (vaadin/flow#28101).
 * <p>
 * System properties: {@code it.base.url}, {@code it.browser} (chromium,
 * firefox or webkit) and {@code it.reports} (false when the server runs with a
 * setting where nothing must be logged).
 * <p>
 * The server logs a violation once, so restart it before running the tests
 * again.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BrowserReportsIT {

    private static final String BASE_URL = System.getProperty("it.base.url",
            "http://localhost:8080/");
    private static final String BROWSER = System.getProperty("it.browser",
            "chromium");
    private static final boolean REPORTS = Boolean
            .parseBoolean(System.getProperty("it.reports", "true"));
    private static final String REPORT = "The browser reports a Content Security Policy violation";

    private final HttpClient http = HttpClient.newHttpClient();
    private Playwright playwright;
    private Browser browser;
    private Page page;

    @BeforeAll
    void startBrowser() {
        playwright = Playwright.create();
        BrowserType type = switch (BROWSER) {
        case "firefox" -> playwright.firefox();
        case "webkit" -> playwright.webkit();
        default -> playwright.chromium();
        };
        browser = type.launch();
    }

    @AfterAll
    void stopBrowser() {
        playwright.close();
    }

    @BeforeEach
    void openView() {
        page = newPage("");
    }

    @AfterEach
    void closeView() {
        page.close();
    }

    // What the feature promises

    @ParameterizedTest
    @ValueSource(strings = { "image", "shadowImage", "detachedImage" })
    void imageFromOtherOrigin(String violation) {
        String id = violate(violation);
        assertLogged(1, entry -> entry.contains("\"img-src\"")
                && entry.contains(id));
    }

    @Test
    void fetchFromOtherOrigin() {
        String id = violate("fetchOtherOrigin");
        assertLogged(1, entry -> entry.contains("\"connect-src\"")
                && entry.contains(id));
    }

    @Test
    void frameFromOtherOrigin() {
        violate("frame");
        assertLogged(1, entry -> entry.contains("\"frame-src\"")
                && entry.contains(".blocked.invalid"));
    }

    @Test
    void inlineScriptAddedByScript_isNoViolation() {
        violate("inlineScript");
        assertLogged(0, entry -> entry.contains("\"script-src-elem\""));
    }

    @Test
    void inlineHandler() {
        violate("inlineHandler");
        page.waitForTimeout(1000);
        // Some browsers report it when it is set, some when it runs, or both
        int logged = count(entry -> entry.contains("\"script-src-attr\"")
                && entry.contains("inline JavaScript")
                && isFromViolationsJs(entry));
        assertEquals(REPORTS, logged > 0, () -> "Server log:\n"
                + String.join("\n", entries()));
    }

    @Test
    void blobWorker() {
        assumeFalse("firefox".equals(BROWSER),
                "Firefox does not report this one");
        violate("blobWorker");
        assertLogged(1, entry -> entry.contains("\"worker-src\"")
                && entry.contains("\"blob"));
    }

    /** One entry for each place: eval, new Function, and the shared one. */
    @Test
    void stringsCompiledAsJavaScript() {
        int before = count(BrowserReportsIT::isEval);
        violate("evalString");
        violate("newFunction");
        violate("twoEvalsSamePlace");
        assertLogged(before + 3, BrowserReportsIT::isEval);
    }

    @Test
    void sameViolationFromSeveralPages_loggedOnce() {
        String id = UUID.randomUUID().toString();
        call(page, "sameImageTwice", id);
        try (Page other = newPage("")) {
            call(other, "image", id);
            assertLogged(1, entry -> entry.contains(id));
        }
    }

    @Test
    void moreThan100Violations_restIsDropped_otherPagesStillLogged() {
        String id = violate("flood");
        // A fresh page may have used some of its 100 before
        page.waitForTimeout(3000);
        int logged = count(entry -> entry.contains(id));
        if (REPORTS) {
            assertTrue(logged > 50 && logged <= 100, "logged " + logged);
            assertEquals(1, entries().stream()
                    .filter(entry -> entry.contains("has now sent 100"))
                    .count(), "notes about the limit");
        } else {
            assertEquals(0, logged);
        }
        try (Page other = newPage("")) {
            String otherId = UUID.randomUUID().toString();
            call(other, "image", otherId);
            assertLogged(1, entry -> entry.contains(otherId));
        }
    }

    @Test
    void violationWhileModalDialogIsOpen() {
        page.click("#open-modal");
        page.waitForSelector("vaadin-dialog[opened]",
                new Page.WaitForSelectorOptions()
                        .setState(WaitForSelectorState.ATTACHED));
        String id = violate("image");
        assertLogged(1, entry -> entry.contains(id));
    }

    @Test
    void forgedLineBreak_staysInOneEntry() {
        assumeTrue(REPORTS);
        String id = violate("forgedLineBreak");
        assertLogged(1, entry -> entry.contains(id)
                && !entry.contains("<LF>") && entry.contains("forged entry"));
    }

    // Known limits

    /** The PR says that violations from before Flow loads are not seen. */
    @Test
    void violationBeforeFlowLoads_notLogged() {
        String id = UUID.randomUUID().toString();
        try (Page early = newPage("?early=" + id)) {
            early.waitForTimeout(2000);
            assertEquals(0, count(entry -> entry.contains(id)));
        }
    }

    /** The event is fired in the document of the frame, not of the page. */
    @Test
    void violationInSrcdocFrame_notLogged() {
        String id = violate("srcdocFrame");
        page.waitForTimeout(2000);
        assertEquals(0, count(entry -> entry.contains(id)));
    }

    // Findings of the first review

    @Test
    void manyImagesFromOneOrigin_oneEntryWithoutQuery() {
        String id = violate("manyFromOneOrigin");
        assertLogged(1, entry -> entry.contains(id)
                && !entry.contains("secret"));
    }

    @Test
    void message_saysWhatToDo() {
        String id = violate("image");
        assertLogged(1, entry -> entry.contains("nothing is blocked yet")
                && entry.contains("add \"https://" + id + ".blocked.invalid\"")
                && entry.contains("getContentSecurityPolicy()"));
    }

    /** Flow's client adds both at the same place in its code. */
    @Test
    void differentInlineHandlers_bothLogged() {
        assumeTrue(REPORTS);
        page.click("#first-handler");
        page.click("#second-handler");
        page.waitForTimeout(1500);
        // Chromium reports a handler when it is set and when it runs
        for (String code : List.of("window.first = 1", "window.second = 2")) {
            assertTrue(count(entry -> entry.contains(code)) > 0,
                    () -> code + " is missing. Server log:\n"
                            + String.join("\n", entries()));
        }
    }

    /** The policy needs 'report-sample' for this. */
    @Test
    void sampleIsLogged() {
        assumeTrue(REPORTS);
        violate("evalForSample");
        page.waitForTimeout(1000);
        assertTrue(count(entry -> entry.contains("It begins with")) > 0,
                () -> "Server log:\n" + String.join("\n", entries()));
    }

    /** One missing origin must not use up the limit of the page. */
    @Test
    void otherViolationAfterManyImagesFromOneOrigin_logged() {
        assumeTrue(REPORTS);
        int before = count(BrowserReportsIT::isEval);
        violate("manyFromOneOriginThenEval");
        page.waitForTimeout(1500);
        assertLogged(before + 1, BrowserReportsIT::isEval);
    }

    @Test
    void violationWhileUiIsDisabled_logged() {
        assumeTrue(REPORTS);
        page.click("#disable-ui");
        String src = page.waitForSelector("#disabled-image",
                new Page.WaitForSelectorOptions()
                        .setState(WaitForSelectorState.ATTACHED))
                .getAttribute("src");
        assertLogged(1, entry -> entry.contains(src));
    }

    @Test
    void forgedUnicodeLineBreak_replaced() {
        assumeTrue(REPORTS);
        String id = violate("forgedUnicodeLineBreak");
        assertLogged(1, entry -> entry.contains(id)
                && !entry.contains("\u0085") && !entry.contains("\u2028"));
    }

    @Test
    void forgedNull_noError() {
        assumeTrue(REPORTS);
        long before = entries().stream()
                .filter(entry -> entry.contains("NullPointerException"))
                .count();
        violate("forgedNull");
        page.waitForTimeout(3000);
        assertEquals(before, entries().stream()
                .filter(entry -> entry.contains("NullPointerException"))
                .count(), () -> "Server log:\n" + String.join("\n", entries()));
    }

    private static boolean isEval(String entry) {
        return entry.contains("compiling a string as JavaScript")
                && isFromViolationsJs(entry);
    }

    /** The file itself in development mode, or the bundle it is in. */
    private static boolean isFromViolationsJs(String entry) {
        return entry.contains("/violations.js")
                || entry.contains("/generated-flow-imports");
    }

    private Page newPage(String query) {
        Page result = browser.newContext().newPage();
        result.navigate(BASE_URL + query);
        result.waitForSelector("#show-log");
        return result;
    }

    private String violate(String violation) {
        String id = UUID.randomUUID().toString();
        call(page, violation, id);
        return id;
    }

    private static void call(Page page, String violation, String id) {
        // In a timer, since the browser allows eval while Playwright evaluates
        page.evaluate(
                "([name, id]) => void setTimeout(() => window.violations[name](id))",
                List.of(violation, id));
    }

    /**
     * Waits for the expected number of entries, and then a little longer so
     * that one too many is noticed.
     */
    private void assertLogged(int expected, Predicate<String> matcher) {
        int target = REPORTS ? expected : 0;
        long end = System.currentTimeMillis() + 5000;
        while (REPORTS && count(matcher) < target
                && System.currentTimeMillis() < end) {
            page.waitForTimeout(100);
        }
        page.waitForTimeout(500);
        assertEquals(target, count(matcher), () -> "Server log:\n"
                + String.join("\n", entries()));
    }

    private int count(Predicate<String> matcher) {
        return (int) entries().stream()
                .filter(entry -> entry.contains(REPORT)).filter(matcher)
                .count();
    }

    private List<String> entries() {
        try {
            return http.send(
                    HttpRequest.newBuilder(URI.create(BASE_URL + "server-log"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString()).body().lines()
                    .toList();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
