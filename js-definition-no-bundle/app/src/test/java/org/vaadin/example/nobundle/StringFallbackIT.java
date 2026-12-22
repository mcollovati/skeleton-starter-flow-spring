package org.vaadin.example.nobundle;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.assertions.LocatorAssertions;

/**
 * Checks the string-fallback profile (vaadin/flow#28105): the string call
 * that a {@code @JsStringFallback} interface stands in for runs. The script
 * checks the startup log for the dev bundle check.
 */
class StringFallbackIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    @Test
    void fb1_stringCallRuns() {
        try (Playwright playwright = Playwright.create(
                new Playwright.CreateOptions().setEnv(
                        Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")))) {
            Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions().setChannel("chrome"));
            Page page = browser.newPage();
            List<String> errors = new ArrayList<>();
            page.onConsoleMessage(message -> {
                if ("error".equals(message.type())) {
                    errors.add(message.text());
                }
            });
            page.navigate(BASE_URL + "/string-fallback");
            try {
                assertThat(page.locator("#fb1-target")).hasText("FB1:ok",
                        new LocatorAssertions.HasTextOptions()
                                .setTimeout(180_000));
            } finally {
                System.out.println("Browser console errors: " + errors);
            }
        }
    }
}
