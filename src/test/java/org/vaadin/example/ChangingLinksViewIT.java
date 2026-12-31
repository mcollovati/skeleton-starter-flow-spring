package org.vaadin.example;

import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Clicks every link of {@link ChangingLinksView} in Chrome. Run with
 * {@code mvn -Pit verify}.
 */
class ChangingLinksViewIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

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

    static Stream<Arguments> links() {
        return ChangingLinksViewTest.links();
    }

    @ParameterizedTest
    @MethodSource("links")
    void click_listenerChangesLink_clickedLinkFollowed(
            ChangingLinksView.Type type, ChangingLinksView.Change change) {
        try (Page page = browser.newPage()) {
            page.navigate(BASE_URL + "/changing-links");

            page.locator("#" + ChangingLinksView.id(type, change)).click();

            assertThat(page.locator("#other-view")).isVisible();
            // Give a second navigation time to show
            page.waitForTimeout(500);
            assertThat(page.locator("#other-view")).isVisible();
        }
    }
}
