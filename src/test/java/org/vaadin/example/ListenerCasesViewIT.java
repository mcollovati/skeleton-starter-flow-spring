package org.vaadin.example;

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

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Clicks the links of {@link ListenerCasesView} in Chrome. Run with
 * {@code mvn -Pit verify}.
 */
class ListenerCasesViewIT {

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
        page.navigate(BASE_URL + "/listener-cases");
        assertThat(page.locator("#listener-cases-view")).isVisible();
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    @ParameterizedTest
    @EnumSource
    void click(ListenerCase link) {
        page.locator("#" + link.id()).click();

        // Give a wrong navigation time to show
        page.waitForTimeout(1000);
        assertThat(page.locator("#" + link.expectedView)).isVisible();
        if (link.isGroup()) {
            assertThat(page.locator("#" + link.id())).hasJSProperty("expanded",
                    true);
        }
        Page clicked = context.newPage();
        clicked.navigate(BASE_URL + "/clicked");
        assertThat(clicked.locator("#clicked-view"))
                .hasText("clicked: " + link.expectedClicked());
    }
}
