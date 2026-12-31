package org.vaadin.example;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Clicks every anchor of {@link AnchorsView} in Chrome. Run with
 * {@code mvn -Pit verify}.
 */
class AnchorsViewIT {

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

    @ParameterizedTest
    @EnumSource
    void click(AnchorCase link) {
        List<Download> downloads = new ArrayList<>();
        try (Page page = browser.newPage()) {
            page.onDownload(downloads::add);
            page.navigate(BASE_URL + "/anchors");

            page.locator("#" + link.id()).click();

            if (link == AnchorCase.DOWNLOAD) {
                page.waitForCondition(() -> !downloads.isEmpty());
            }
            if (link.expectedView.equals("anchors-view")) {
                // Give a wrong navigation time to show
                page.waitForTimeout(1000);
                assertThat(page.locator("#anchors-view")).isVisible();
                assertThat(page.locator("#message"))
                        .hasText(link.expectedText);
            } else {
                assertThat(page.locator("#" + link.expectedView))
                        .hasText(link.expectedText);
            }
        }
    }
}
