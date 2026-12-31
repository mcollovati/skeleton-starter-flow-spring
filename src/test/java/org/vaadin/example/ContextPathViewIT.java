package org.vaadin.example;

import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Clicks every anchor of {@link ContextPathView} in Chrome. Needs the
 * application at the context path {@code /ctx}. Run with
 * {@code SERVER_SERVLET_CONTEXT_PATH=/ctx mvn -Pit verify
 * -Dtest=MainViewTest -Dit.test=ContextPathViewIT}.
 */
@EnabledIfEnvironmentVariable(named = "SERVER_SERVLET_CONTEXT_PATH", matches = ContextPathCase.CONTEXT_PATH)
class ContextPathViewIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080") + ContextPathCase.CONTEXT_PATH;

    private static Playwright playwright;
    private static Browser browser;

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

    @ParameterizedTest
    @EnumSource
    void click(ContextPathCase link) {
        try (Page page = browser.newPage()) {
            page.navigate(BASE_URL + "/context-path");
            page.locator("#" + link.id()).waitFor();
            // Lost when the browser loads a new page, kept by the router
            page.evaluate("() => { window.samePage = true; }");

            page.locator("#" + link.id()).click();
            // Give the navigation, or a wrong one, time to show
            page.waitForTimeout(1500);

            assertEquals(link.opensOtherView,
                    page.locator("#other-view").isVisible(), page.url());
            assertEquals(link.opensOtherView,
                    page.evaluate("() => window.samePage === true"),
                    "handled by the router");
        }
    }
}
