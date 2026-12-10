package org.vaadin.example.gridvisibility;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
import com.microsoft.playwright.options.LoadState;

/**
 * Checks {@link GridVisibilityView} in a browser while the application runs
 * in production mode with {@code vaadin.contentSecurityPolicy=strict}. Run
 * with {@code mvn -Pit verify}.
 * <p>
 * Every test opens the view in a new page. After each test, the page must
 * have reported no Content Security Policy violation and no browser error:
 * a Grid call that runs before the Grid connector exists shows up there
 * (for example {@code Cannot read properties of undefined (reading
 * 'reset')}).
 */
class GridVisibilityIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    private static Playwright playwright;
    private static Browser browser;

    private BrowserContext context;
    private Page page;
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
        page.addInitScript("""
                window.__cspViolations = [];
                document.addEventListener('securitypolicyviolation', (e) =>
                    window.__cspViolations.push(e.violatedDirective + ' '
                        + e.blockedURI + ' ' + e.sourceFile + ':' + e.lineNumber));
                """);
        page.navigate(BASE_URL + "/grid-visibility");
        assertThat(page.getByText("End of cases")).isVisible();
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

    private void click(String id) {
        page.locator("#" + id).click();
        settle();
    }

    private void settle() {
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(300);
    }

    /** The body cells and header cells of a Grid with exactly this text. */
    private Locator cell(String gridId, String text) {
        return page.locator("#" + gridId + " > vaadin-grid-cell-content")
                .filter(new Locator.FilterOptions().setHasText(
                        Pattern.compile("^\\s*" + escape(text) + "\\s*$")));
    }

    /** Playwright runs the pattern as a JavaScript regex: no \Q...\E. */
    private static String escape(String text) {
        return text.replaceAll("[.*+?^${}()|\\[\\]\\\\]", "\\\\$0");
    }

    private void shows(String gridId, String... texts) {
        for (String text : texts) {
            assertThat(cell(gridId, text).first()).isVisible();
        }
    }

    private void doesNotShow(String gridId, String... texts) {
        for (String text : texts) {
            assertThat(cell(gridId, text)).hasCount(0);
        }
    }

    /** data-order of an element, or null; works when it is not rendered. */
    private Object order(String id) {
        return page.evaluate(
                "id => document.getElementById(id)?.dataset.order ?? null", id);
    }

    @Test
    void v1_hiddenFromStart_elementCallRunsAfterTheConnector() {
        assertNull(order("v1-grid"), "the element call ran while hidden");
        click("v1-show");
        shows("v1-grid", "v1-row-1", "v1-row-3");
        assertEquals("e1:object", order("v1-grid"));
    }

    @Test
    void v2_hideChangeShow_threeRequests() {
        click("v2-hide");
        assertThat(page.locator("#v2-grid")).isHidden();
        click("v2-change");
        click("v2-show");
        shows("v2-grid", "v2-new-1", "v2-new-4");
        doesNotShow("v2-grid", "v2-row-1");
    }

    @Test
    void v3_hideChangeShow_oneRequest() {
        click("v3-all");
        shows("v3-grid", "v3-new-1", "v3-new-2");
        doesNotShow("v3-grid", "v3-row-1");
    }

    @Test
    void v4_changeThenHide_oneRequest() {
        click("v4-change-hide");
        assertThat(page.locator("#v4-grid")).isHidden();
        click("v4-show");
        shows("v4-grid", "v4-new-1", "v4-new-2");
        doesNotShow("v4-grid", "v4-row-1");
    }

    @Test
    void v5_fastToggle_newItemsEachTime() {
        // 9 clicks without waiting for the responses: ends hidden
        for (int i = 0; i < 9; i++) {
            page.locator("#v5-toggle").click();
        }
        settle();
        assertThat(page.locator("#v5-state")).hasText("gen=9 visible=false");
        assertThat(page.locator("#v5-grid")).isHidden();
        click("v5-toggle");
        assertThat(page.locator("#v5-state")).hasText("gen=10 visible=true");
        shows("v5-grid", "v5-gen10-row-1", "v5-gen10-row-2");
        doesNotShow("v5-grid", "v5-gen9-row-1", "v5-gen8-row-1");
    }

    @Test
    void v6_selectAndScrollWhileHidden() {
        click("v6-hide-select-scroll");
        click("v6-show");
        assertThat(page.locator("#v6-selected"))
                .hasText("selected=v6-row-500");
        shows("v6-grid", "v6-row-500");
        doesNotShow("v6-grid", "v6-row-1");
    }

    @Test
    void v7_detailsOpenedWhileHidden() {
        click("v7-hide-details");
        click("v7-show");
        shows("v7-grid", "v7-row-2");
        assertThat(page.locator("#v7-grid").getByText("details of v7-row-2"))
                .isVisible();
    }

    @Test
    void v8_treeGridExpandedWhileHidden() {
        click("v8-hide-expand");
        click("v8-show");
        shows("v8-grid", "v8-root", "v8-child-1", "v8-child-2");
    }

    @Test
    void v9_tabNotSelected() {
        click("v9-change");
        click("v9-select");
        shows("v9-grid", "v9-new-1", "v9-new-2");
        doesNotShow("v9-grid", "v9-row-1");
        click("v9-back");
        click("v9-select");
        shows("v9-grid", "v9-new-1");
    }

    @Test
    void v10_hiddenParentAndGrid() {
        click("v10-hide-both");
        click("v10-show-parent");
        assertThat(page.locator("#v10-grid")).isHidden();
        click("v10-show-grid");
        shows("v10-grid", "v10-new-1", "v10-new-2");
        doesNotShow("v10-grid", "v10-row-1");
    }

    @Test
    void v11_removedWhileHidden_addedBack() {
        click("v11-hide");
        click("v11-remove-change");
        click("v11-add");
        click("v11-show");
        shows("v11-grid", "v11-new-1", "v11-new-2");
        doesNotShow("v11-grid", "v11-row-1");
    }

    @Test
    void v12_columnsChangedWhileHidden() {
        click("v12-hide-columns");
        click("v12-show");
        shows("v12-grid", "v12-name", "v12-upper", "V12-ROW-1");
        assertThat(cell("v12-grid", "v12-length").first()).not().isVisible();
    }

    @Test
    void v13_refreshedWhileHidden() {
        click("v13-hide-refresh");
        click("v13-show");
        shows("v13-grid", "v13-a-edited", "v13-b", "v13-c-added");
        doesNotShow("v13-grid", "v13-a");
    }

    @Test
    void v14_callOrderWhileHidden() {
        click("v14-hide-calls");
        assertNull(order("v14-grid"), "a call ran while the Grid was hidden");
        click("v14-show");
        assertEquals("p1:object,e1:object,p2:object,e2:object",
                order("v14-grid"));
        assertThat(cell("v14-grid", "v14-row-1")).hasCount(0);
        assertThat(page.locator("#v14-grid > vaadin-grid-cell-content")
                .filter(new Locator.FilterOptions().setHasText(
                        Pattern.compile("^v14-new-\\d+$")))
                .first()).isVisible();
        click("v14-visible-calls");
        assertEquals(
                "p1:object,e1:object,p2:object,e2:object,e3:object,p3:object",
                order("v14-grid"));
    }

    @Test
    void v15_gridInDialog() {
        click("v15-open");
        shows("v15-grid", "v15-row-1");
        click("v15-close-change-inside");
        assertThat(page.locator("#v15-grid")).isHidden();
        click("v15-open");
        shows("v15-grid", "v15-new-1", "v15-new-2");
        doesNotShow("v15-grid", "v15-row-1");
    }

    @Test
    void v16_gridProCreatedHidden_thenEdited() {
        click("v16-create");
        assertThat(page.locator("#v16-edited")).hasText("created");
        click("v16-show");
        edit("v16-row-1", "v16-first");
        assertThat(page.locator("#v16-edited")).hasText("edited=v16-first");
        click("v16-hide");
        click("v16-show");
        edit("v16-row-2", "v16-second");
        assertThat(page.locator("#v16-edited")).hasText("edited=v16-second");
        shows("v16-grid", "v16-first", "v16-second");
    }

    private void edit(String cellText, String newText) {
        cell("v16-grid", cellText).first().dblclick();
        page.waitForTimeout(500);
        page.keyboard().press("Control+A");
        page.keyboard().type(newText);
        page.keyboard().press("Enter");
        settle();
    }
}
