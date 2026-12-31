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
 * Clicks every link of {@link ListenersView} in Chrome. Run with
 * {@code mvn -Pit verify}. Requests to vaadin.com are answered by the test.
 */
class ListenersViewIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    private static Playwright playwright;
    private static Browser browser;

    /** The downloads and new windows of the page. */
    private final List<String> events = new ArrayList<>();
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
        page.onDownload(download -> events.add("download"));
        page.onPopup(popup -> events.add("window"));
        page.navigate(BASE_URL + "/listeners");
        assertThat(page.locator("#listeners-view")).isVisible();
        // Lost when the browser loads a new page, kept by the router
        page.evaluate("() => { window.samePage = true; }");
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    @ParameterizedTest
    @EnumSource
    void click_plainListener_calledAndLinkFollowed(ListenerLink link) {
        page.locator("#" + link.id(false)).click();

        switch (link) {
        case ANCHOR, BREADCRUMBS, SIDE_NAV -> {
            assertThat(page.locator("#other-view")).isVisible();
            assertEquals(true, isSamePage(), "handled by the router");
        }
        case ANCHOR_EXTERNAL -> assertThat(page.locator("#external"))
                .isVisible();
        case ANCHOR_ROUTER_IGNORE -> {
            assertThat(page.locator("#other-view")).isVisible();
            assertEquals(false, isSamePage(), "loaded as a full page");
        }
        case ANCHOR_BLANK, ANCHOR_DOWNLOAD -> {
            page.waitForCondition(() -> !events.isEmpty());
            assertEquals(List.of(link == ListenerLink.ANCHOR_BLANK ? "window"
                    : "download"), events);
            assertThat(page.locator("#listeners-view")).isVisible();
        }
        }
        if (link.checkPlainListener) {
            assertListenerCalled(link, false);
        }
    }

    @ParameterizedTest
    @EnumSource
    void click_preventDefault_calledAndLinkNotFollowed(ListenerLink link) {
        page.locator("#" + link.id(true)).click();

        // Give a followed link time to show
        page.waitForTimeout(1000);
        assertThat(page.locator("#listeners-view")).isVisible();
        assertEquals(true, isSamePage(), "still on the same page");
        assertEquals(List.of(), events);
        assertListenerCalled(link, true);
    }

    private void assertListenerCalled(ListenerLink link,
            boolean preventDefault) {
        // The event may still be on its way to the server
        page.waitForTimeout(300);
        Page clicked = context.newPage();
        clicked.navigate(BASE_URL + "/clicked");
        assertThat(clicked.locator("#clicked-view"))
                .hasText("clicked: " + link.id(preventDefault));
    }

    private boolean isSamePage() {
        return (boolean) page.evaluate("() => window.samePage === true");
    }
}
