package org.vaadin.example;

import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Clicks the links of {@link RouterLinksView} in Chrome. Run with
 * {@code mvn -Pit verify}.
 */
class RouterLinksViewIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    private static Playwright playwright;
    private static Browser browser;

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
        page = context.newPage();
        page.navigate(BASE_URL + "/router-links");
        assertThat(page.locator("#router-links-view")).isVisible();
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    @Test
    void click_targetBlank_opensWindow() {
        Page window = page.waitForPopup(() -> click("new-window"));

        assertThat(window.locator("#other-view")).isVisible();
        assertThat(page.locator("#router-links-view")).isVisible();
    }

    @Test
    void click_encodedQuery_decodedOnce() {
        click("encoded-query");

        assertThat(page.locator("#query-view")).hasText("{q=[a&b]}");
    }

    @Test
    void click_plainListener_calledAndLinkFollowed() {
        click("listener-plain");

        assertThat(page.locator("#other-view")).isVisible();
        assertListenerCalled("listener-plain");
    }

    @Test
    void click_componentClickListener_calledAndLinkFollowed() {
        click("component-listener");

        assertThat(page.locator("#other-view")).isVisible();
        assertListenerCalled("component-listener");
    }

    @Test
    void click_preventDefault_calledAndLinkNotFollowed() {
        click("listener-prevented");

        // Give a followed link time to show
        page.waitForTimeout(1000);
        assertThat(page.locator("#router-links-view")).isVisible();
        assertListenerCalled("listener-prevented");
    }

    private void click(String id) {
        page.locator("#" + id).click();
    }

    private void assertListenerCalled(String id) {
        // The event may still be on its way to the server
        page.waitForTimeout(300);
        Page clicked = context.newPage();
        clicked.navigate(BASE_URL + "/clicked");
        assertThat(clicked.locator("#clicked-view")).hasText("clicked: " + id);
    }
}
