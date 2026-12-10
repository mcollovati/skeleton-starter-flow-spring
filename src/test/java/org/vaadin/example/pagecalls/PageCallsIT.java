package org.vaadin.example.pagecalls;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.LoadState;

/**
 * Checks {@link PageCallsView} (vaadin/flow#27810, before it #27769): a call
 * through the page with an element or component argument waits while that
 * element is hidden or not attached. Port of {@code recording/page-calls.mjs}
 * of the branch {@code demo/page-calls-27769}; one test per case, each on a
 * new page.
 * <p>
 * The values with 4 digits (4242, ...) and the strings SECRET-* are markers.
 * The tests look for them in the server responses, to see when the data of a
 * hidden component reaches the browser.
 */
class PageCallsIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    private static Playwright playwright;
    private static Browser browser;

    private BrowserContext context;
    private Page page;
    private String initialHtml;
    private final List<Response> responses = new ArrayList<>();
    private final List<String> consoleErrors = new ArrayList<>();
    private final List<String> pageErrors = new ArrayList<>();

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
        context = browser.newContext(new Browser.NewContextOptions()
                .setViewportSize(1400, 900));
        page = context.newPage();
        page.setDefaultTimeout(10000);
        page.onConsoleMessage(message -> {
            // Case N plays a video that does not exist on purpose
            if ("error".equals(message.type())
                    && !String.valueOf(message.location())
                            .contains("no-such-video")) {
                consoleErrors.add(message.text());
            }
        });
        page.onPageError(error -> pageErrors.add(error));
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
        Response response = page.navigate(BASE_URL + "/page-calls");
        initialHtml = response.text();
        assertThat(page.getByText("End of checks")).isVisible();
        settle();
    }

    @AfterEach
    void noCspViolationsOrBrowserErrors() {
        try {
            Object violations = page.evaluate("() => window.__cspViolations");
            assertEquals(List.of(), violations, "CSP violations");
            assertEquals(List.of(), pageErrors, "page errors");
            assertEquals(List.of(), consoleErrors, "console errors");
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
        for (Response r : new ArrayList<>(responses.subList(from,
                responses.size()))) {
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

    private String initial() {
        return initialHtml + bodies(0);
    }

    private Object data(String id, String key) {
        return page.evaluate(
                "([i, k]) => document.getElementById(i)?.dataset[k] ?? null",
                List.of(id, key));
    }

    /** A hidden element keeps no id on the client: read it through a box. */
    private Object boxed(String box) {
        return page.evaluate(
                "b => document.querySelector('#' + b + ' > *')?.dataset.marked ?? null",
                box);
    }

    private String text(String id) {
        return page.locator("#" + id).textContent();
    }

    private Object nullMarks() {
        return page.evaluate("() => window.__nullMarks ?? 0");
    }

    private static int count(String all, String part) {
        return all.split(Pattern.quote(part), -1).length - 1;
    }

    @Test
    void a_hiddenFromStart() {
        assertFalse(initial().contains("4242"), "4242 sent while hidden");
        int from = since();
        click("a-show");
        assertTrue(sent(from, "4242"), "4242 sent when shown");
        assertEquals("3", data("a-spark", "points"));
    }

    @Test
    void b_hideThenUpdate() {
        int from = since();
        click("b-hide-update");
        assertFalse(sent(from, "5353"), "5353 sent while hidden");
        from = since();
        click("b-show");
        assertTrue(sent(from, "5353"), "5353 sent when shown");
        assertEquals("4", data("b-spark", "points"));
    }

    @Test
    void c_updateThenHide() {
        int from = since();
        click("c-update-hide");
        assertFalse(sent(from, "5454"), "5454 sent while hidden");
        from = since();
        click("c-show");
        assertTrue(sent(from, "5454"), "5454 sent when shown");
        assertEquals("5", data("c-spark", "points"));
    }

    @Test
    void d_hiddenGauge_initBeforeSetValue() {
        assertFalse(initial().contains("7171"), "7171 sent while hidden");
        int from = since();
        click("d-show");
        assertTrue(sent(from, "7171"), "7171 sent when shown");
        assertThat(page.locator("#d-gauge .acme-gauge-label"))
                .hasText("7171 %");
    }

    @Test
    void e_pageCallRunsBeforeElementCall() {
        click("e-hide-calls");
        assertEquals(null, data("e-spark", "seen"));
        click("e-show");
        assertEquals("6", data("e-spark", "points"));
        // 6 means that the page call ran first
        assertEquals("6", data("e-spark", "seen"));
    }

    @Test
    void f_updateThenMove() {
        int from = since();
        click("f-move");
        assertTrue(sent(from, "6464"));
        assertEquals("4", data("f-spark", "points"));
        assertEquals("f-right", page.evaluate(
                "() => document.getElementById('f-spark')?.parentElement?.id"));
    }

    /**
     * Documented behaviour of vaadin/flow#27810: a call made before the
     * element is detached in the same request is kept, and sent on
     * re-attach ahead of the init call of onAttach. The plain Sparkline
     * connector then fails in the browser; case S shows the connector
     * pattern that the Page Javadoc recommends.
     */
    @Test
    void g_updateThenRemove_keptCallRunsBeforeInit() {
        int from = since();
        click("g-update-remove");
        assertFalse(sent(from, "7575"), "7575 sent while detached");
        assertEquals(false, page.evaluate(
                "() => !!document.getElementById('g-spark')"));
        from = since();
        click("g-add");
        assertEquals(2, count(bodies(from), "[1,7575,3,4,5]"),
                "kept update and init are both sent");
        assertEquals(1, pageErrors.size(), "browser error: " + pageErrors);
        assertTrue(pageErrors.get(0).contains("setAttribute"),
                pageErrors.get(0));
        // expected, as documented
        pageErrors.clear();
        consoleErrors.clear();
    }

    @Test
    void g2_hideAndUpdate_removeLater_heldUpdateDropped() {
        int from = since();
        click("g2-hide-update");
        assertFalse(sent(from, "8686"));
        from = since();
        click("g2-remove");
        assertFalse(sent(from, "8686"));
        from = since();
        click("g2-add");
        assertEquals(1, count(bodies(from), "[1,8686,3]"), "only init sent");
        assertEquals("3", data("g2-spark", "points"));
    }

    @Test
    void s_updateThenRemove_ownerlessSetup() {
        int from = since();
        click("s-update-remove");
        assertFalse(sent(from, "9797"));
        click("s-add");
        assertEquals("5", data("s-spark", "points"));
    }

    @Test
    void h_callBeforeAttach() {
        int from = since();
        click("h-call");
        assertFalse(sent(from, "SECRET-H1"));
        assertEquals(0, ((Number) nullMarks()).intValue());
        click("h-attach");
        assertEquals("SECRET-H1", data("h-later", "marked"));
        click("h-same-request");
        assertEquals("SECRET-H2", data("h-same", "marked"));
        from = since();
        click("h-never");
        assertFalse(sent(from, "SECRET-H3"), "never attached: dropped");
        assertEquals(0, ((Number) nullMarks()).intValue());
    }

    @Test
    void i_optionalElement() {
        click("i-hide-later");
        int from = since();
        click("i-param");
        assertTrue(sent(from, "SECRET-I1"), "param, never shown: sent");
        System.out.println("info I1 in the browser at once: owner="
                + data("i-owner", "marked") + ", optional="
                + boxed("i-other-box"));

        from = since();
        click("i-param-bound");
        assertTrue(sent(from, "SECRET-I5"));
        assertEquals("SECRET-I5", data("i-owner", "marked"));
        assertEquals("SECRET-I5", boxed("i-later-box"));

        from = since();
        click("i-param-hidden-owner");
        assertFalse(sent(from, "SECRET-I2"), "hidden owner: held");

        from = since();
        click("i-method");
        assertTrue(sent(from, "SECRET-I3"), "method, never shown: sent");
        System.out.println("info I3 in the browser at once: target="
                + boxed("i-hidden-box"));

        from = since();
        click("i-method-bound");
        assertTrue(sent(from, "SECRET-I6"));
        assertEquals("SECRET-I6", boxed("i-later-box"));

        from = since();
        int before = ((Number) nullMarks()).intValue();
        click("i-method-detached");
        assertTrue(sent(from, "SECRET-I4"), "never attached: sent with null");
        assertEquals(before + 1, ((Number) nullMarks()).intValue());

        from = since();
        click("i-show");
        assertTrue(sent(from, "SECRET-I2"), "owner shown: held call sent");
        assertEquals("SECRET-I2", data("i-owner", "marked"));
        assertEquals("SECRET-I2", boxed("i-other-box"));
        click("i-show-target");
        System.out.println("info I3 after the target is shown: target="
                + boxed("i-hidden-box"));
    }

    @Test
    void j_componentParameter() {
        int from = since();
        click("j-call");
        assertFalse(sent(from, "SECRET-J1"));
        from = since();
        click("j-show");
        assertTrue(sent(from, "SECRET-J1"));
        assertEquals("SECRET-J1", boxed("j-box"));
    }

    @Test
    void o_vaadinComponentsInHiddenContainer() {
        for (String marker : List.of("o-grid-row-1", "o-tree-root",
                "o-list-1", "o-combo-1")) {
            assertFalse(initial().contains(marker), marker + " sent");
        }
        click("o-show");
        page.waitForTimeout(800);
        Locator box = page.locator("#o-box");
        assertThat(box.locator("vaadin-grid-cell-content")
                .filter(new Locator.FilterOptions().setHasText("o-grid-row-1"))
                .first()).isVisible();
        assertThat(box.locator("vaadin-grid-cell-content")
                .filter(new Locator.FilterOptions().setHasText("o-tree-child"))
                .first()).isVisible();
        assertThat(box.locator("vaadin-virtual-list span")
                .filter(new Locator.FilterOptions().setHasText("o-list-1"))
                .first()).isVisible();
        assertThat(box.locator("vaadin-tab")
                .filter(new Locator.FilterOptions().setHasText("o-tab-2")))
                .isVisible();
        box.locator("vaadin-combo-box input").click();
        assertThat(page.locator("vaadin-combo-box-item")
                .filter(new Locator.FilterOptions().setHasText("o-combo-1")))
                .isVisible();
        page.keyboard().press("Escape");
    }

    /**
     * String calls are unchanged by design: a matched fallback keeps the
     * timing of the string call in every CSP mode, so it is not held.
     */
    @Test
    void q_stringCallMatchedByFallback_notHeld() {
        int from = since();
        click("q-call");
        assertTrue(sent(from, "SECRET-Q1"), "sent as before");
        click("q-show");
        assertEquals("SECRET-Q1", boxed("q-box"));
    }

    @Test
    void r_elementCall_optionalElement() {
        click("r-method-try");
        assertTrue(text("r-method").startsWith("element: refused"),
                text("r-method"));
        click("r-hide-later");
        int from = since();
        click("r-call");
        assertFalse(sent(from, "SECRET-R1"), "R1 held");
        assertFalse(sent(from, "SECRET-R2"), "R2 held");
        click("r-show");
        assertEquals("SECRET-R1:r-other", boxed("r-never-box"));
        assertEquals("SECRET-R2:r-other", boxed("r-later-box"));
    }

    @Test
    void k_twoOwners_pageRefuses_elementAccepts() {
        click("k-try");
        assertTrue(text("k-page").startsWith("page: refused"),
                text("k-page"));
        assertEquals("element: accepted", text("k-element"));
        assertEquals("k-first+k-second", data("k-first", "linked"));
    }

    @Test
    void l_misplacedOptionalElement_refused() {
        click("l-try");
        assertTrue(text("l-page").startsWith("page: refused"),
                text("l-page"));
        assertTrue(text("l-element").startsWith("element: refused"),
                text("l-element"));
    }

    @Test
    void m_disabledOwner_info() {
        click("m-ping");
        page.waitForTimeout(500);
        System.out.println("info M disabled owner: " + text("m-page") + " | "
                + text("m-element") + " | " + text("m-optional"));
        assertEquals("enabled: pong", text("m-optional"));
    }

    @Test
    void n_mediaPlayOfDisabledPlayer() {
        click("n-hide-later");
        click("n-play");
        page.waitForTimeout(1500);
        assertFalse(text("n-visible-result").contains("waiting"),
                text("n-visible-result"));
        assertFalse(text("n-later-result").contains("waiting"),
                text("n-later-result"));
        System.out.println("info N never-shown player: "
                + text("n-hidden-result"));
        click("n-show");
        page.waitForTimeout(1500);
        System.out.println("info N never-shown player after it is shown: "
                + text("n-hidden-result"));
        // the browser refuses to play the missing source: expected errors
        consoleErrors.removeIf(e -> e.contains("no-such-video")
                || e.contains("404") || e.contains("Failed to load"));
    }

    @Test
    void p_gridPro_textEditor() {
        click("p-create-text");
        assertEquals("created", text("p-created"));
        editFirstCell("p-grid-text");
        assertTrue(text("p-edited").contains("p-new"), text("p-edited"));
    }

    @Test
    void p_gridPro_customEditor() {
        click("p-create-custom");
        assertEquals("created custom", text("p-created"));
        editFirstCell("p-grid-custom");
        assertTrue(text("p-edited").contains("custom: p-new"),
                text("p-edited"));
    }

    private void editFirstCell(String gridId) {
        page.locator("#" + gridId + " vaadin-grid-cell-content")
                .filter(new Locator.FilterOptions().setHasText("p-row-1"))
                .first().dblclick();
        page.waitForTimeout(500);
        page.keyboard().press("Control+A");
        page.keyboard().type("p-new");
        page.keyboard().press("Enter");
        settle();
    }
}
