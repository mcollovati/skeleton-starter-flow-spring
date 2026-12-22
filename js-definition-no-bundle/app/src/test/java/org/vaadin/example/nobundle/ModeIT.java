package org.vaadin.example.nobundle;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.assertions.PlaywrightAssertions;

/**
 * Checks {@link ModeView} (vaadin/flow#28172, #28173) against
 * {@code it.expect}, a comma-separated list of key=value pairs that
 * scripts/csp-mode-cases.sh sets for each run. Keys that are not given are not
 * checked:
 * <ul>
 * <li>csp: the mode the application runs with (off, warn, strict)</li>
 * <li>build: contentSecurityPolicy in the build info file, or none</li>
 * <li>header: the policy header of the page: none, report-only, enforced or
 * both</li>
 * </ul>
 * M1, a JavaScript string, must be refused with strict and run otherwise.
 */
class ModeIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    private static Playwright playwright;
    private static Browser browser;

    @BeforeAll
    static void openBrowser() {
        playwright = Playwright.create(new Playwright.CreateOptions()
                .setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")));
        browser = playwright.chromium()
                .launch(new BrowserType.LaunchOptions().setChannel("chrome"));
        PlaywrightAssertions.setDefaultAssertionTimeout(10000);
    }

    @AfterAll
    static void closeBrowser() {
        if (playwright != null) {
            playwright.close();
        }
    }

    private static Map<String, String> expected() {
        Map<String, String> map = new LinkedHashMap<>();
        for (String pair : System.getProperty("it.expect", "").split(",")) {
            int at = pair.indexOf('=');
            if (at > 0) {
                map.put(pair.substring(0, at).trim(),
                        pair.substring(at + 1).trim());
            }
        }
        return map;
    }

    private static String header(Response response) {
        Map<String, String> headers = response.headers();
        boolean enforced = headers.containsKey("content-security-policy");
        boolean reportOnly = headers
                .containsKey("content-security-policy-report-only");
        if (enforced && reportOnly) {
            return "both";
        }
        return enforced ? "enforced" : reportOnly ? "report-only" : "none";
    }

    @Test
    void mode() {
        Map<String, String> expected = expected();
        Page page = browser.newContext().newPage();
        Response response = page.navigate(BASE_URL + "/mode");
        assertThat(page.locator("#mode-csp")).isVisible(
                new LocatorAssertions.IsVisibleOptions().setTimeout(
                        Boolean.getBoolean("it.devMode") ? 180_000 : 10_000));

        Map<String, String> actual = new LinkedHashMap<>();
        actual.put("csp", page.locator("#mode-csp").textContent());
        actual.put("build", page.locator("#mode-build").textContent());
        actual.put("header", header(response));
        actual.put("override", page.locator("#mode-override").textContent());
        System.out.println("ModeIT actual: " + actual);

        Map<String, String> checked = new LinkedHashMap<>();
        expected.keySet().forEach(key -> checked.put(key, actual.get(key)));
        assertEquals(expected, checked, "mode page, all values: " + actual);

        page.locator("#m1-run").click();
        if ("strict".equals(actual.get("csp"))) {
            assertThat(page.locator("#m1-result"))
                    .hasText(Pattern.compile("^failed: "));
            assertThat(page.locator("#m1-target")).hasText("Not run");
        } else {
            assertThat(page.locator("#m1-target")).hasText("M1:ok");
        }
    }
}
