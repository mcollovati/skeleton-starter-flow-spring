package org.vaadin.example.nobundle;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.assertions.LocatorAssertions;

/**
 * Opens SeedView of the seed profile, so that development mode builds its dev
 * bundle and saves it in src/main/bundles. Waits until the view shows.
 */
class SeedIT {

    @Test
    void seedViewShows() {
        Assumptions.assumeTrue(Boolean.getBoolean("it.seed"),
                "Only with the seed profile");
        try (Playwright playwright = Playwright.create(
                new Playwright.CreateOptions().setEnv(
                        Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")))) {
            Page page = playwright.chromium()
                    .launch(new BrowserType.LaunchOptions()
                            .setChannel("chrome"))
                    .newPage();
            page.navigate(System.getProperty("it.baseUrl",
                    "http://localhost:8080") + "/");
            assertThat(page.locator("#seed")).isVisible(
                    new LocatorAssertions.IsVisibleOptions()
                            .setTimeout(180_000));
        }
    }
}
