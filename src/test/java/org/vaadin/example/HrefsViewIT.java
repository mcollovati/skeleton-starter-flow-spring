package org.vaadin.example;

import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Route;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Clicks every link of {@link HrefsView} in Chrome. Run with
 * {@code mvn -Pit verify}. Requests to vaadin.com are answered by the test.
 */
class HrefsViewIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    // The same description as in HrefsViewTest
    private static final String DESCRIBE_PAGE = """
            () => {
                if (document.querySelector('#external')) {
                    return 'external';
                }
                if (document.querySelector('vaadin-text-field')) {
                    return 'main-view: ';
                }
                if (document.querySelector('#hrefs-view')) {
                    return 'hrefs-view: ';
                }
                if (document.body.innerText.includes('Could not navigate to')) {
                    return 'not found';
                }
                const view = document.querySelector('[id$="-view"]');
                return view ? view.id + ': ' + view.textContent
                    : 'no view: ' + document.body.innerText.slice(0, 200);
            }
            """;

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
    void click(HrefCase link) {
        try (BrowserContext context = browser.newContext()) {
            context.route(url -> url.contains("//vaadin.com"),
                    route -> route.fulfill(new Route.FulfillOptions()
                            .setContentType("text/html")
                            .setBody("<div id='external'>vaadin.com</div>")));
            Page page = context.newPage();
            page.navigate(BASE_URL + "/hrefs");

            page.locator("#" + link.id()).click();
            // Give the navigation, or a wrong one, time to show
            page.waitForTimeout(1500);

            // Handed to the mail client, so the browser stays on the view
            String expected = link.name().endsWith("_MAILTO")
                    ? HrefCase.Constants.STAYS
                    : link.expected;
            assertEquals(expected, page.evaluate(DESCRIBE_PAGE));
        }
    }
}
