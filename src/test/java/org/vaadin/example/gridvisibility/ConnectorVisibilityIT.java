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
 * Checks {@link ConnectorVisibilityView} in a browser while the application
 * runs in production mode with {@code vaadin.contentSecurityPolicy=strict}.
 * Run with {@code mvn -Pit verify}. After each test, the page must have
 * reported no Content Security Policy violation and no browser error.
 */
class ConnectorVisibilityIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");

    /**
     * ComboBox and MultiSelectComboBox set up their connector with an element
     * call when they are attached (initConnector), not with a page call like
     * Grid. An element call that the application makes in the constructor,
     * before the attach, is queued first, so it runs before $connector
     * exists. The same on 25.4.0-rc3 (Flow 25.4.0-rc2, before
     * vaadin/flow#27810): not a change of #27810. The test asserts it, so that
     * a change of this order is seen.
     */
    private static final String COMBO_CALL_BEFORE_CONNECTOR = "e1:undefined";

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
        page.navigate(BASE_URL + "/connector-visibility");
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

    private void click(String id) {
        page.locator("#" + id).click();
        settle();
    }

    private void settle() {
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.waitForTimeout(300);
    }

    /** Playwright runs the pattern as a JavaScript regex: no \Q...\E. */
    private static Pattern exactly(String text) {
        return Pattern.compile("^\\s*"
                + text.replaceAll("[.*+?^${}()|\\[\\]\\\\]", "\\\\$0")
                + "\\s*$");
    }

    private Locator withText(String selector, String text) {
        return page.locator(selector)
                .filter(new Locator.FilterOptions().setHasText(exactly(text)));
    }

    /** data-order of an element, or null; works when it is not rendered. */
    private Object order(String id) {
        return page.evaluate(
                "id => document.getElementById(id)?.dataset.order ?? null", id);
    }

    private void openAndExpect(String comboId, String itemTag,
            String visible, String absent) {
        page.locator("#" + comboId + " input").click();
        assertThat(withText(itemTag, visible).first()).isVisible();
        if (absent != null) {
            assertThat(withText(itemTag, absent)).hasCount(0);
        }
        page.keyboard().press("Escape");
        settle();
    }

    @Test
    void c1_comboBoxHiddenFromStart() {
        assertNull(order("c1-combo"), "element call ran while hidden");
        click("c1-show");
        assertEquals(COMBO_CALL_BEFORE_CONNECTOR, order("c1-combo"));
        openAndExpect("c1-combo", "vaadin-combo-box-item", "c1-item-2",
                null);
    }

    @Test
    void c2_comboBoxChangedWhileHidden() {
        click("c2-hide-change");
        assertThat(page.locator("#c2-combo")).isHidden();
        click("c2-show");
        assertThat(page.locator("#c2-combo input")).hasValue("c2-new-2");
        assertEquals("e2:object", order("c2-combo"));
        openAndExpect("c2-combo", "vaadin-combo-box-item", "c2-new-1",
                "c2-item-1");
    }

    @Test
    void c3_lazyComboBoxHiddenFromStart() {
        click("c3-show");
        page.locator("#c3-combo input").pressSequentially("item-150");
        assertThat(withText("vaadin-combo-box-item", "c3-item-150").first())
                .isVisible();
        assertThat(withText("vaadin-combo-box-item", "c3-item-1"))
                .hasCount(0);
        page.keyboard().press("Escape");
        settle();
    }

    @Test
    void m1_multiSelectComboBoxSelectedWhileHidden() {
        click("m1-select");
        click("m1-show");
        assertEquals(COMBO_CALL_BEFORE_CONNECTOR, order("m1-combo"));
        // The chips keep the text in their label property, and a narrow
        // field moves some into the overflow chip: read the selected items
        assertEquals(List.of("m1-item-1", "m1-item-3"), page.evaluate(
                "() => document.getElementById('m1-combo').selectedItems.map(i => i.label)"));
        openAndExpect("m1-combo", "vaadin-multi-select-combo-box-item",
                "m1-item-4", null);
    }

    @Test
    void d1_datePickerHiddenFromStart() {
        assertNull(order("d1-date"), "element call ran while hidden");
        click("d1-show");
        assertThat(page.locator("#d1-date input")).hasValue("24.12.2026");
        assertEquals("e1:object", order("d1-date"));
    }

    @Test
    void d2_datePickerChangedWhileHidden() {
        assertThat(page.locator("#d2-date input")).hasValue("2.1.2026");
        click("d2-hide-change");
        click("d2-show");
        assertThat(page.locator("#d2-date input")).hasValue("12/24/2026");
    }

    @Test
    void t1_timePickerHiddenFromStart() {
        assertNull(order("t1-time"), "element call ran while hidden");
        click("t1-show");
        assertThat(page.locator("#t1-time input")).hasValue("2:30 PM");
        assertEquals("e1:object", order("t1-time"));
    }

    @Test
    void t2_timePickerChangedWhileHidden() {
        assertThat(page.locator("#t2-time input")).hasValue("9:15 AM");
        click("t2-hide-change");
        click("t2-show");
        assertThat(page.locator("#t2-time input")).hasValue("14:30");
    }

    @Test
    void b1_tabsHiddenFromStart() {
        click("b1-show");
        click("b1-tab-2");
        assertThat(page.locator("#b1-selected")).hasText("selected=b1-tab-2");
        click("b1-add");
        click("b1-tab-3");
        assertThat(page.locator("#b1-selected")).hasText("selected=b1-tab-3");
    }

    @Test
    void b2_tabsChangedWhileHidden() {
        click("b2-hide-change");
        assertThat(page.locator("#b2-selected")).hasText("selected=b2-tab-3");
        click("b2-show");
        assertThat(page.locator("#b2-tab-3")).hasAttribute("selected", "");
        assertThat(page.locator("#b2-tab-1")).hasCount(0);
        click("b2-tab-2");
        assertThat(page.locator("#b2-selected")).hasText("selected=b2-tab-2");
    }

    @Test
    void l1_virtualListHiddenFromStart() {
        assertNull(order("l1-list"), "element call ran while hidden");
        click("l1-show");
        assertThat(withText("#l1-list span", "l1-item-1").first())
                .isVisible();
        assertEquals("e1:object", order("l1-list"));
    }

    @Test
    void l2_virtualListChangedWhileHidden() {
        click("l2-hide-change");
        click("l2-show");
        assertThat(withText("#l2-list span", "l2-new-251").first())
                .isVisible();
        assertThat(withText("#l2-list span", "l2-item-1")).hasCount(0);
        assertEquals("e2:object", order("l2-list"));
    }
}
