package org.vaadin.example.gridvisibility;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.LoadState;

/**
 * Checks {@link MessageListVisibilityView}: the items and text of a hidden
 * MessageList are not sent to the browser until the list is shown, and then
 * the list shows the latest state. The SECRET-ML* markers are looked for in
 * the initial page and in every UIDL response. After each test, the page must
 * have reported no CSP violation and no browser error.
 */
class MessageListVisibilityIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    private static Playwright playwright;
    private static Browser browser;

    private BrowserContext context;
    private Page page;
    private String initialHtml;
    private final List<Response> responses = new ArrayList<>();
    private final List<String> consoleErrors = new ArrayList<>();

    @BeforeAll
    static void launchBrowser() {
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
        page.setDefaultTimeout(10000);
        page.onConsoleMessage(message -> {
            if ("error".equals(message.type())) {
                consoleErrors.add(message.text());
            }
        });
        page.onPageError(error -> consoleErrors.add("page error: " + error));
        page.onResponse(r -> {
            if (r.url().contains("v-r=uidl")) {
                responses.add(r);
            }
        });
        page.addInitScript("""
                window.__cspViolations = [];
                document.addEventListener('securitypolicyviolation', (e) =>
                    window.__cspViolations.push(e.violatedDirective + ' '
                        + e.blockedURI + ' ' + e.sourceFile + ':' + e.lineNumber));
                """);
        initialHtml = page.navigate(BASE_URL + "/message-list-visibility")
                .text();
        assertThat(page.getByText("End of cases")).isVisible();
        settle();
    }

    @AfterEach
    void noCspViolationsOrBrowserErrors() {
        try {
            Object violations = page.evaluate("() => window.__cspViolations");
            assertEquals(List.of(), violations, "CSP violations");
            assertEquals(List.of(), consoleErrors, "browser errors");
        } finally {
            context.close();
        }
    }

    private void settle() {
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(400);
    }

    private void click(String id) {
        page.locator("#" + id).click();
        settle();
    }

    private int since() {
        return responses.size();
    }

    private String bodies(int from) {
        StringBuilder all = new StringBuilder();
        for (Response r : new ArrayList<>(
                responses.subList(from, responses.size()))) {
            try {
                all.append(r.text()).append('\n');
            } catch (RuntimeException e) {
                // body not available
            }
        }
        return all.toString();
    }

    private boolean sent(int from, String marker) {
        return bodies(from).contains(marker);
    }

    private void shows(String listId, String text) {
        assertThat(page.locator("#" + listId).getByText(text).first())
                .isVisible();
    }

    @Test
    void ml1_hiddenFromStart() {
        assertFalse(initialHtml.contains("SECRET-ML1"),
                "sent in the initial page");
        assertFalse(sent(0, "SECRET-ML1"), "sent while hidden");
        int from = since();
        click("ml1-show");
        assertTrue(sent(from, "SECRET-ML1"), "sent when shown");
        shows("ml1-list", "SECRET-ML1 first");
    }

    @Test
    void ml2_setItemsWhileHidden() {
        int from = since();
        click("ml2-hide-set");
        assertFalse(sent(from, "SECRET-ML2"), "sent while hidden");
        from = since();
        click("ml2-show");
        assertTrue(sent(from, "SECRET-ML2"), "sent when shown");
        shows("ml2-list", "SECRET-ML2 new");
        assertThat(page.locator("#ml2-list").getByText("ml2 public"))
                .hasCount(0);
    }

    @Test
    void ml3_streamAndAddWhileHidden() {
        int from = since();
        click("ml3-hide");
        click("ml3-append");
        click("ml3-append");
        click("ml3-add");
        assertFalse(sent(from, "SECRET-ML3"), "sent while hidden");
        from = since();
        click("ml3-show");
        assertTrue(sent(from, "SECRET-ML3"), "sent when shown");
        shows("ml3-list", "ml3 start SECRET-ML3a SECRET-ML3a");
        shows("ml3-list", "SECRET-ML3b added");
        // the added item comes after the streamed one
        List<String> messages = page.locator("#ml3-list vaadin-message")
                .allTextContents();
        assertEquals(2, messages.size(), messages.toString());
        assertTrue(messages.get(0).contains("ml3 start"), messages.toString());
        assertTrue(messages.get(1).contains("SECRET-ML3b"),
                messages.toString());
    }

    @Test
    void ml4_hiddenParent() {
        int from = since();
        click("ml4-hide-set");
        assertFalse(sent(from, "SECRET-ML4"), "sent while hidden");
        from = since();
        click("ml4-show");
        assertTrue(sent(from, "SECRET-ML4"), "sent when shown");
        shows("ml4-list", "SECRET-ML4 new");
    }

    @Test
    void ml5_removedWhileHidden_addedBack() {
        int from = since();
        click("ml5-hide-set-remove");
        assertFalse(sent(from, "SECRET-ML5"), "sent while hidden");
        from = since();
        click("ml5-add-show");
        assertTrue(sent(from, "SECRET-ML5"), "sent when shown");
        shows("ml5-list", "SECRET-ML5 new");
        assertThat(page.locator("#ml5-list").getByText("ml5 public"))
                .hasCount(0);
    }

    @Test
    void ml6_markdownWhileHidden() {
        int from = since();
        click("ml6-hide-markdown");
        assertFalse(sent(from, "SECRET-ML6"), "sent while hidden");
        click("ml6-show");
        assertThat(page.locator("#ml6-list strong").getByText("SECRET-ML6 bold"))
                .isVisible();
    }

    @Test
    void ml7_streamAfterHiddenAndShown() {
        click("ml7-hide-show");
        click("ml7-append");
        shows("ml7-list", "ml7 start ml7-more");
        click("ml7-hide");
        click("ml7-show");
        click("ml7-append");
        shows("ml7-list", "ml7 start ml7-more ml7-more");
    }
}
