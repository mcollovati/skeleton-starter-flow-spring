package org.vaadin.example.nobundle;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.assertions.PlaywrightAssertions;

/**
 * Checks the profiles requires-bundle and requires-bundle-control
 * (vaadin/flow#28107). {@code it.extraCases} selects the tests of the profile
 * that is on.
 * <p>
 * requires-bundle: RB1-RB3 show their text in every setup, and none of their
 * JavaScript is in a UIDL response, so nothing was sent as a string. With
 * Flow before #28107 and CSP off, RB1-RB3 are sent as strings: RB1 and RB3
 * fail with a ReferenceError, and the UIDL has the RB2 marker.
 * <p>
 * requires-bundle-control: with {@code it.strings=true} (CSP off, no project
 * bundle) RB0 is sent as a string and fails; otherwise it shows its text.
 */
class RequiresBundleIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");
    private static final boolean STRINGS = Boolean.getBoolean("it.strings");

    private static Playwright playwright;
    private static Browser browser;
    private BrowserContext context;
    private Page page;
    private final List<String> uidl = new ArrayList<>();
    private final List<String> consoleErrors = new ArrayList<>();

    @BeforeAll
    static void openBrowser() {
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
    void openContext() {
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
                    uidl.add(response.text().replace("\\u0027", "'"));
                } catch (RuntimeException e) {
                    // The page may close before the body is read
                }
            }
        });
    }

    @AfterEach
    void closeContext() {
        if (!consoleErrors.isEmpty()) {
            System.out.println("Browser console errors: " + consoleErrors);
        }
        context.close();
    }

    private void open(String route, String firstRun) {
        page.navigate(BASE_URL + "/" + route);
        // In development mode the first request may wait for a dev bundle
        // build, which runs after the server has started
        assertThat(page.locator("#" + firstRun)).isVisible(
                new LocatorAssertions.IsVisibleOptions().setTimeout(
                        Boolean.getBoolean("it.devMode") ? 180_000 : 10_000));
    }

    private void run(String id) {
        page.locator("#" + id + "-run").click();
        page.waitForTimeout(500);
    }

    private void assertNotSent(String marker) {
        page.waitForTimeout(300);
        boolean sent = uidl.stream().anyMatch(body -> body.contains(marker));
        assertEquals(false, sent, "JavaScript with '" + marker
                + "' was sent as a string in a UIDL response");
    }

    @Test
    @EnabledIfSystemProperty(named = "it.extraCases", matches = "requires-bundle")
    void rb1_requiresBundle_runsFromTheBundle() {
        open("requires-bundle", "rb1-run");
        run("rb1");
        assertThat(page.locator("#rb1-target")).hasText("RB1:true");
        assertNotSent("RB1-js");
    }

    @Test
    @EnabledIfSystemProperty(named = "it.extraCases", matches = "requires-bundle")
    void rb2_otherMethodOfTheInterface_runsFromTheBundle() {
        open("requires-bundle", "rb2-run");
        run("rb2");
        assertThat(page.locator("#rb2-target")).hasText("RB2:plain");
        assertNotSent("RB2-js");
    }

    @Test
    @EnabledIfSystemProperty(named = "it.extraCases", matches = "requires-bundle")
    void rb3_inheritedRequiresBundle_runsFromTheBundle() {
        open("requires-bundle", "rb3-run");
        run("rb3");
        assertThat(page.locator("#rb3-target")).hasText("RB3:true");
        assertNotSent("RB3-js");
    }

    @Test
    @EnabledIfSystemProperty(named = "it.extraCases", matches = "requires-bundle-control")
    void rb0_withoutTheAttribute() {
        open("requires-bundle-control", "rb0-run");
        run("rb0");
        if (STRINGS) {
            page.waitForTimeout(1000);
            assertThat(page.locator("#rb0-target")).hasText("Not run");
            boolean sent = uidl.stream()
                    .anyMatch(body -> body.contains("RB0-js"));
            assertEquals(true, sent, "RB0 was not sent as a string");
        } else {
            assertThat(page.locator("#rb0-target")).hasText("RB0:true");
        }
    }
}
