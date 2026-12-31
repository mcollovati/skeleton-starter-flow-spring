package org.vaadin.example;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Clicks every link of {@link RouterLinkCasesView} in Chrome. Run with
 * {@code mvn -Pit verify}.
 */
class RouterLinkCasesViewIT {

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
    void click(RouterLinkCase link) {
        try (BrowserContext context = browser.newContext()) {
            Page page = context.newPage();
            List<Download> downloads = new ArrayList<>();
            page.onDownload(downloads::add);
            page.navigate(BASE_URL + "/router-link-cases");
            assertThat(page.locator("#router-link-cases-view")).isVisible();
            // Lost when the browser loads a new page
            page.evaluate("window.samePage = true");
            Runnable click = () -> page.locator("#" + link.id()).click();

            switch (link.result) {
            case NEW_WINDOW -> {
                assertTargetViewShown(page.waitForPopup(click), link);
                assertThat(page.locator("#router-link-cases-view"))
                        .isVisible();
            }
            case STAYS -> {
                click.run();
                // Give a wrong navigation time to show
                page.waitForTimeout(1000);
                assertThat(page.locator("#router-link-cases-view"))
                        .isVisible();
                assertEquals(link.name().startsWith("DOWNLOAD") ? 1 : 0,
                        downloads.size());
                assertEquals(1, context.pages().size());
            }
            default -> {
                click.run();
                assertTargetViewShown(page, link);
                assertEquals(link.result == RouterLinkCase.Result.ROUTED,
                        page.evaluate("window.samePage === true"));
                assertEquals(1, context.pages().size());
            }
            }
        }
    }

    private static void assertTargetViewShown(Page page, RouterLinkCase link) {
        assertThat(page.locator("#" + link.targetView)).isVisible();
        if (link.targetText != null) {
            assertThat(page.locator("#" + link.targetView))
                    .hasText(link.targetText);
        }
    }
}
