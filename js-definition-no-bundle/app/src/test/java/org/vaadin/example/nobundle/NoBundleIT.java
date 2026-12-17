package org.vaadin.example.nobundle;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.assertions.PlaywrightAssertions;

/**
 * Checks {@link NoBundleView} (vaadin/flow#27884): every case works, in
 * development and in production mode, whether the bundle has the functions
 * or not.
 * <p>
 * {@code it.strings} says whether the bundle lacks the functions, so that the
 * JavaScript must be sent as strings: true with the CSP mode off and no
 * bundle of the application (development mode with the pre-compiled dev
 * bundle, or a production build with vaadin.reuse.production.bundle). The
 * test then finds the JavaScript in the UIDL responses. Otherwise it must not
 * find it.
 */
class NoBundleIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");
    private static final Path SERVER_LOG = Path
            .of(System.getProperty("it.serverLog", "target/server.log"));
    private static final boolean STRINGS = Boolean.getBoolean("it.strings");

    private static Playwright playwright;
    private static Browser browser;

    private BrowserContext context;
    private Page page;
    private final List<String> consoleErrors = new ArrayList<>();
    private final List<String> uidl = new ArrayList<>();

    @BeforeAll
    static void launchBrowser() {
        playwright = Playwright.create(new Playwright.CreateOptions()
                .setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")));
        browser = playwright.chromium()
                .launch(new BrowserType.LaunchOptions().setChannel("chrome"));
        PlaywrightAssertions.setDefaultAssertionTimeout(10000);
    }

    @AfterAll
    static void closeBrowser() {
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void openPage() {
        context = browser.newContext();
        page = context.newPage();
        page.onConsoleMessage(message -> {
            if ("error".equals(message.type())) {
                consoleErrors.add(message.text());
            }
        });
        page.onPageError(error -> consoleErrors.add("page error: " + error));
        page.onResponse(response -> {
            if (response.url().contains("v-r=uidl")) {
                try {
                    uidl.add(response.text().replace("\\u0027", "'")
                            .replace("\\u003c", "<").replace("\\u003e", ">")
                            .replace("\\u0026", "&"));
                } catch (RuntimeException e) {
                    // The page may close before the body is read
                }
            }
        });
        page.navigate(BASE_URL + "/");
        // In development mode the first request may wait for a dev bundle
        // build, which runs after the server has started
        assertThat(page.locator("#p1-run")).isVisible(
                new LocatorAssertions.IsVisibleOptions().setTimeout(
                        Boolean.getBoolean("it.devMode") ? 180_000 : 10_000));
    }

    @AfterEach
    void closePage() {
        if (!consoleErrors.isEmpty()) {
            System.out.println("Browser console errors: " + consoleErrors);
        }
        context.close();
    }

    @Test
    void p1_elementCall() {
        run("p1");
        assertThat(target("p1")).hasText("P1:marked");
        assertSent("P1-js");
    }

    @Test
    void p2_elementCallWithResult() {
        run("p2");
        assertThat(result("p2")).hasText("P2:42");
        assertSent("P2-js");
    }

    @Test
    void p3_pageCallThis() {
        run("p3");
        // The bundled function is strict code, and so is the string
        assertThat(target("p3")).hasText("P3:null");
        assertSent("P3-js");
    }

    @Test
    void p4_filterSnippet() {
        run("p4");
        target("p4").press("y");
        target("p4").press("x");
        assertThat(result("p4")).hasText("P4:keydown");
        assertSent("P4-js");
    }

    @Test
    void p5_eventDataSnippet() {
        run("p5");
        target("p5").press("k");
        assertThat(result("p5")).hasText("P5:k:data");
        assertSent("P5-js");
    }

    @Test
    void p6_initializerSnippet() {
        run("p6");
        assertThat(target("p6")).hasText("P6:initialized");
        assertSent("P6-js");
    }

    @Test
    void p7_annotationFilterAndEventData() {
        run("p7");
        target("p7").press("a");
        target("p7").press("u");
        assertThat(result("p7")).hasText("P7:u");
        // No check of the UIDL: the expressions are always sent, as the keys
        // of the listener settings
    }

    @Test
    void p8_snippetPassedToCall() {
        run("p8");
        assertThat(target("p8")).hasText("P8:snippet:call");
        assertSent("P8-js");
        assertSent("P8-snippet-js");
    }

    @Test
    void noMissingFunctionReported() throws IOException {
        for (String id : List.of("p1", "p3", "p4", "p6", "p7")) {
            run(id);
        }
        page.waitForTimeout(1000);
        List<String> reported = Files.readAllLines(SERVER_LOG).stream()
                .filter(line -> line.contains(
                        "declares JavaScript that was not included"))
                .toList();
        assertTrue(reported.isEmpty(), "unexpected errors: " + reported);
    }

    private void run(String id) {
        page.locator("#" + id + "-run").click();
        assertThat(page.locator("#status")).hasText("called " + id);
    }

    private Locator target(String id) {
        return page.locator("#" + id + "-target");
    }

    private Locator result(String id) {
        return page.locator("#" + id + "-result");
    }

    private void assertSent(String marker) {
        page.waitForTimeout(300);
        boolean sent = uidl.stream().anyMatch(body -> body.contains(marker));
        assertEquals(STRINGS, sent, "JavaScript with '" + marker
                + "' in a UIDL response (strings " + STRINGS + ")");
    }
}
