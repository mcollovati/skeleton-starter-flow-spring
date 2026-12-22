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
 * Checks {@code HotView} after a hotswap (vaadin/flow#28105). The application
 * runs in the dev loop, which scripts/hotswap-cases.sh starts; this test does
 * not start it.
 * <p>
 * {@code it.expect} lists what each case must show after its Run button is
 * clicked, as {@code h1=H1:v2,h2=h2:not run}. "not run" means the call fails
 * in the browser and the target keeps its first text.
 */
class HotswapIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    @Test
    void casesShowWhatIsExpected() {
        String expect = System.getProperty("it.expect", "");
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
            page.onPageError(error -> errors.add("page error: " + error));
            String first = expect.split("=", 2)[0].trim();
            page.navigate(BASE_URL + "/" + System.getProperty("it.route", "hot"));
            assertThat(page.locator("#" + first + "-run")).isVisible(
                    new LocatorAssertions.IsVisibleOptions()
                            .setTimeout(180_000));
            try {
                for (String pair : expect.split(",")) {
                    String[] parts = pair.split("=", 2);
                    String id = parts[0].trim();
                    String text = parts[1].trim();
                    page.locator("#" + id + "-run").click();
                    if (text.endsWith("not run")) {
                        page.waitForTimeout(2000);
                    }
                    assertThat(page.locator("#" + id + "-target"))
                            .hasText(text);
                }
            } finally {
                System.out.println("Browser console errors: " + errors);
            }
        }
    }
}
