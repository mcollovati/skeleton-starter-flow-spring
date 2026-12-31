package org.vaadin.example;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Route;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Clicks every link of {@link LinksView} in Chrome, to show what the testers
 * have to simulate. Run with {@code mvn -Pit verify}. Requests to vaadin.com
 * are answered by the test, so nothing leaves the machine.
 */
class LinksViewIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    private static Playwright playwright;
    private static Browser browser;

    private final List<Page> popups = new ArrayList<>();
    private BrowserContext context;
    private Page page;

    @BeforeAll
    static void launchBrowser() {
        // Uses the installed Chrome, so no browser is downloaded
        playwright = Playwright.create(new Playwright.CreateOptions()
                .setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")));
        browser = playwright.chromium()
                .launch(new BrowserType.LaunchOptions().setChannel("chrome"));
    }

    @AfterAll
    static void closeBrowser() {
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void openView() {
        context = browser.newContext();
        context.route(url -> url.contains("//vaadin.com"),
                route -> route.fulfill(new Route.FulfillOptions()
                        .setContentType("text/html")
                        .setBody("<div id='external'>vaadin.com</div>")));
        page = context.newPage();
        page.onPopup(popups::add);
        page.navigate(BASE_URL + "/links");
        assertThat(page.locator("#anchor-relative")).isVisible();
        // Lost when the browser loads a new page, kept by the router
        page.evaluate("() => { window.samePage = true; }");
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    @ParameterizedTest
    @EnumSource
    void click(LinkCase link) {
        page.locator("#" + link.id()).click();

        switch (link.expected) {
        case ROUTES_TO_OTHER -> {
            assertThat(page.locator("#other-view")).isVisible();
            assertEquals(true, isSamePage(), "handled by the router");
        }
        case ROUTES_TO_ROOT -> {
            assertThat(page.locator("vaadin-text-field")).isVisible();
            assertThat(page).hasURL(BASE_URL + "/#sec");
            assertEquals(true, isSamePage(), "handled by the router");
        }
        case OPENS_WINDOW -> {
            page.waitForCondition(() -> !popups.isEmpty());
            assertThat(popups.get(0).locator("#other-view")).isVisible();
            assertThat(page.locator("#anchor-relative")).isVisible();
        }
        case LEAVES_ROUTER -> {
            if (link == LinkCase.ANCHOR_MAILTO) {
                // Handed to the mail client; give a wrong route time to show
                page.waitForTimeout(1000);
                assertThat(page.locator("#anchor-relative")).isVisible();
                assertEquals(BASE_URL + "/links", page.url());
            } else {
                assertThat(page.locator(
                        link == LinkCase.ANCHOR_ROUTER_IGNORE ? "#other-view"
                                : "#external")).isVisible();
                assertEquals(false, isSamePage(), "loaded as a full page");
            }
        }
        }
    }

    private boolean isSamePage() {
        return (boolean) page.evaluate("() => window.samePage === true");
    }
}
