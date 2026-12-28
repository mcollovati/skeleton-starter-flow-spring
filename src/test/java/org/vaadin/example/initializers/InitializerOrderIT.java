package org.vaadin.example.initializers;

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
import com.microsoft.playwright.PlaywrightException;

/**
 * Checks {@code /initializer-order} (vaadin/flow#27792) in production mode with
 * the strict Content Security Policy. The tests with {@code _27792} in the name
 * fail without that PR.
 */
class InitializerOrderIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    private static Playwright playwright;
    private static Browser browser;

    private BrowserContext context;
    private Page page;
    private final List<String> consoleErrors = new ArrayList<>();
    private final List<String> responses = new ArrayList<>();
    private int mark;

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

    @BeforeEach
    void open() {
        context = browser.newContext();
        page = context.newPage();
        page.onConsoleMessage(message -> {
            if ("error".equals(message.type())) {
                consoleErrors.add(message.text());
            }
        });
        page.onPageError(error -> consoleErrors.add("page error: " + error));
        page.onRequestFinished(request -> {
            if (request.url().contains("v-r=")
                    || request.url().endsWith("/initializer-order")) {
                try {
                    responses.add(request.response().text());
                } catch (PlaywrightException e) {
                    // A response without a body
                }
            }
        });
        // Without the flag, the client logs no errors in production mode
        page.addInitScript("""
                localStorage.setItem('vaadin.browserLog', 'true');
                window.__cspViolations = [];
                document.addEventListener('securitypolicyviolation', (e) =>
                    window.__cspViolations.push(e.violatedDirective));
                """);
        page.navigate(BASE_URL + "/initializer-order");
        assertThat(page.locator("#o24-add")).isAttached();
        page.waitForFunction(
                "() => (window.__initLog || []).includes('init:basic')");
        page.waitForTimeout(300);
        mark = log().size();
    }

    @AfterEach
    void noCspViolationsOrConsoleErrors() {
        try {
            assertEquals(List.of(),
                    page.evaluate("() => window.__cspViolations"),
                    "CSP violations");
            assertEquals(List.of(), consoleErrors, "console errors");
        } finally {
            context.close();
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> log() {
        return (List<String>) page.evaluate("() => window.__initLog || []");
    }

    /** Clicks and checks exactly which steps the click adds to the log. */
    private void click(String id, String... expected) {
        page.locator("#" + id).click();
        long end = System.nanoTime() + 3_000_000_000L;
        while (log().size() < mark + expected.length
                && System.nanoTime() < end) {
            page.waitForTimeout(50);
        }
        // For steps that must not be there
        page.waitForTimeout(300);
        List<String> all = log();
        List<String> added = List.copyOf(all.subList(mark, all.size()));
        mark = all.size();
        assertEquals(List.of(expected), added, "steps after " + id);
    }

    private void assertSent(String marker, boolean sent) {
        assertEquals(sent, String.join("", responses).contains(marker),
                marker + " sent to the browser");
    }

    private void assertAndClearError(String text) {
        assertTrue(consoleErrors.stream().anyMatch(e -> e.contains(text)),
                "console errors: " + consoleErrors);
        consoleErrors.clear();
    }

    @Test
    void o1_runsOnAttach() {
        assertTrue(log().contains("init:basic"));
    }

    @Test
    void o2_hidden_nothingSentUntilShown() {
        assertSent("SECRET-HIDDEN", false);
        assertFalse(log().toString().contains("SECRET-HIDDEN"));
        click("o2-show", "init:SECRET-HIDDEN", "call:SECRET-HIDDEN:ok");
    }

    @Test
    void o3_detachAttachLater_cleanupThenNewRun() {
        click("o3-remove", "cleanup:reattach");
        click("o3-add", "init:reattach");
    }

    @Test
    void o4_moveInOneRoundTrip_nothingRuns() {
        click("o4-move");
        assertThat(page.locator("#o4-right")).hasText("move");
    }

    @Test
    void o5_callThenDetach_attachLater_initializerFirst_27792() {
        click("o5-call-remove", "cleanup:held");
        click("o5-add", "init:held", "call:held:ok");
    }

    @Test
    void o6_callBeforeInitializer_initializerFirst_27792() {
        click("o6-add", "init:early", "call:early:ok");
    }

    @Test
    void o6b_callBeforeInitializer_hidden_initializerFirst_27792() {
        click("o6b-show", "init:hidden-early", "call:hidden-early:ok");
    }

    @Test
    void o7_registrationRemoved_cleanupAndNoNewRun() {
        click("o7-unregister", "cleanup:unregistered");
        click("o7-remove");
        click("o7-add");
    }

    @Test
    void o9_promise_loggedAsError() {
        click("o9-add", "init:promise");
        assertAndClearError("must return a function");
    }

    @Test
    void o10_number_loggedAsError() {
        click("o10-add", "init:number");
        assertAndClearError("must return a function");
    }

    @Test
    void o11_pageCallAfterInitializer_initializerFirst() {
        click("o11-after", "init:page-after", "page:page-after:ok");
    }

    @Test
    void o11_pageCallBeforeInitializer_initializerFirst_27792() {
        click("o11-before", "init:page-before", "page:page-before:ok");
    }

    @Test
    void o11_pageCallWithOptionalElement_notMoved() {
        click("o11-optional", "page:page-optional:missing",
                "init:page-optional");
    }

    @Test
    void o13_callThenReplace_orderOfTheJavaCalls() {
        click("o13-replace", "call:replaced:ok", "cleanup:replaced",
                "init:replacement");
    }

    @Test
    void o14_callThenRemove_callFindsConnector() {
        click("o14-remove", "call:removed:ok", "cleanup:removed");
    }

    @Test
    void o15_componentReplacesInitializer_keepsWorking() {
        assertThat(page.locator("#o15-label")).hasText("40 %");
        page.locator("#o15-units").click();
        assertThat(page.locator("#o15-label")).hasText("40 units");
        page.locator("#o15-raise").click();
        assertThat(page.locator("#o15-label")).hasText("50 units");
    }

    @Test
    void o17_replaceThenCall_callFindsNewConnector() {
        click("o17-replace", "cleanup:old", "init:new", "call:new:ok");
    }

    @Test
    void o18_listArgumentChanged_notSentOnChange() {
        click("o18-change");
        assertSent("SECRET-ADDED", false);
        click("o18-remove", "cleanup:mutable");
        click("o18-add", "init:mutable:data=public|SECRET-ADDED");
    }

    @Test
    void o19_hiddenParent_nothingSentUntilShown() {
        assertSent("SECRET-PARENT", false);
        click("o19-show", "init:SECRET-PARENT", "call:SECRET-PARENT:ok");
    }

    @Test
    void o20_otherElementVisible() {
        click("o20-visible", "init:o20-visible:other=connected",
                "call:o20-visible:ok");
    }

    @Test
    void o20_otherElementHidden() {
        click("o20-hidden", "init:o20-hidden:other=connected",
                "call:o20-hidden:ok");
        assertSent("SECRET-OTHER", false);
        click("o20-show");
    }

    @Test
    void o20_otherElementDetached() {
        click("o20-detached", "init:o20-detached:other=null",
                "call:o20-detached:ok");
        click("o20-attach");
    }

    @Test
    void o21_throwing_callStillRuns() {
        click("o21-add", "init:throws", "call:throws:missing");
        assertAndClearError("probe throws throws");
        click("o21-remove");
        click("o21-add", "init:throws", "call:throws:missing");
        assertAndClearError("probe throws throws");
        click("o21-unregister", "call:throws:missing");
    }

    @Test
    void o22_constructorAndOnAttach_constructorFirst() {
        click("o22-add", "init:constructor", "init:on-attach");
        page.locator("#o22-remove").click();
        page.waitForFunction("n => window.__initLog.length >= n", mark + 2);
        page.waitForTimeout(300);
        // The order of the cleanups is not specified
        assertEquals(List.of("cleanup:constructor", "cleanup:on-attach"),
                log().subList(mark, log().size()).stream().sorted().toList());
        mark = log().size();
        click("o22-add", "init:constructor", "init:on-attach");
    }

    @Test
    void o23_callOfAnotherElementInBetween_staysAfterInitializer_27792() {
        click("o23-add", "init:child", "call:child:ok", "call:parent:missing");
    }

    @Test
    void o24_callsBetweenInitializers_initializersFirst_27792() {
        click("o24-add", "init:first", "init:second", "call:a:ok", "call:b:ok",
                "call:c:ok");
    }

    // O25-O27: two initializers, see
    // https://github.com/vaadin/flow/pull/27792#issuecomment-7553847876

    @Test
    void o25_replaceA_callUsesB_removeB_orderOfTheJavaCalls() {
        click("o25-run", "cleanup:o25-A", "init:o25-A2", "call:b:o25-B",
                "cleanup:o25-B");
        click("o25-call-a", "call:a:o25-A2");
    }

    @Test
    void o26_callUsesB_removeB_replaceA_orderOfTheJavaCalls() {
        click("o26-run", "call:b:o26-B", "cleanup:o26-B", "cleanup:o26-A",
                "init:o26-A2");
    }

    @Test
    void o27_asO25ThenDetach_attachLater_onlyTheNewInitializerRuns() {
        page.locator("#o27-run").click();
        page.waitForFunction("n => window.__initLog.length >= n", mark + 2);
        page.waitForTimeout(300);
        // The order of the cleanups is not specified
        assertEquals(List.of("cleanup:o27-A", "cleanup:o27-B"),
                log().subList(mark, log().size()).stream().sorted().toList());
        mark = log().size();
        click("o27-add", "init:o27-A2", "call:b:missing");
    }

    @Test
    void o28_callThenFirstInitializer_existingElement_orderOfTheJavaCalls() {
        click("o28-run", "call:late:missing", "init:late");
    }
}
