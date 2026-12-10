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
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.MouseButton;

/**
 * Checks {@link RendererMenuVisibilityView}: the captures and item data of a
 * LitRenderer and the items of a ContextMenu do not reach the browser while
 * their component is hidden, and everything works after it is shown. The
 * SECRET-* markers are looked for in the initial page and in every UIDL
 * response. After each test, the page must have reported no CSP violation
 * and no browser error.
 */
class RendererMenuVisibilityIT {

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
        initialHtml = page.navigate(BASE_URL + "/renderer-menu-visibility")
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

    private boolean sentSoFar(String marker) {
        return initialHtml.contains(marker) || bodies(0).contains(marker);
    }

    private boolean sent(int from, String marker) {
        return bodies(from).contains(marker);
    }

    private Locator menuItem(String text) {
        return page.locator("vaadin-context-menu-item")
                .filter(new Locator.FilterOptions().setHasText(text));
    }

    private void rightClick(Locator locator) {
        locator.click(new Locator.ClickOptions().setButton(MouseButton.RIGHT));
        settle();
    }

    private void pick(String text) {
        assertThat(menuItem(text).first()).isVisible();
        menuItem(text).first().click();
        settle();
    }

    // ------------------------------------------------------------ LitRenderer

    @Test
    void lr1_gridRendererHiddenFromStart() {
        assertFalse(sentSoFar("SECRET-LR1"), "sent while hidden");
        int from = since();
        click("lr1-show");
        assertTrue(sent(from, "SECRET-LR1-cap"), "capture sent when shown");
        assertThat(page.locator("#lr1-grid .lr-cell").first())
                .hasText("SECRET-LR1-cap: SECRET-LR1-item");
    }

    @Test
    void lr2_rendererColumnAddedWhileHidden() {
        int from = since();
        click("lr2-hide-add");
        assertFalse(sent(from, "SECRET-LR2"), "sent while hidden");
        from = since();
        click("lr2-show");
        assertTrue(sent(from, "SECRET-LR2-cap"), "capture sent when shown");
        assertThat(page.locator("#lr2-grid .lr-cell").first())
                .hasText("SECRET-LR2-cap: SECRET-LR2-item");
    }

    @Test
    void lr3_templateFunctionAfterHideAndShow() {
        click("lr3-hide");
        click("lr3-show");
        page.locator("#lr3-grid .lr-pick")
                .filter(new Locator.FilterOptions().setHasText("lr3-row-2"))
                .click();
        settle();
        assertThat(page.locator("#lr3-picked")).hasText("picked=lr3-row-2");
    }

    @Test
    void lr4_virtualListRendererHiddenFromStart() {
        assertFalse(sentSoFar("SECRET-LR4"), "sent while hidden");
        click("lr4-show");
        assertThat(page.locator("#lr4-list .lr-cell").first())
                .hasText("SECRET-LR4-cap: SECRET-LR4-item");
    }

    @Test
    void lr5_comboBoxRendererHiddenFromStart() {
        assertFalse(sentSoFar("SECRET-LR5"), "sent while hidden");
        click("lr5-show");
        page.locator("#lr5-combo input").click();
        assertThat(page.locator("vaadin-combo-box-item .lr-cell").first())
                .hasText("SECRET-LR5-cap: SECRET-LR5-item");
        page.keyboard().press("Escape");
        settle();
    }

    // ------------------------------------------------------------ ContextMenu

    @Test
    void cm1_menuTargetHiddenFromStart() {
        assertFalse(sentSoFar("SECRET-CM1"), "sent while hidden");
        click("cm1-show");
        rightClick(page.locator("#cm1-target"));
        pick("SECRET-CM1 item");
        assertThat(page.locator("#cm1-clicked")).hasText("clicked=cm1");
    }

    @Test
    void cm2_openOnClickChangedWhileHidden() {
        click("cm2-hide-change");
        click("cm2-show");
        page.locator("#cm2-target").click();
        settle();
        pick("cm2 item");
        assertThat(page.locator("#cm2-clicked")).hasText("clicked=cm2");
    }

    @Test
    void cm3_targetRemovedWhileHidden_addedBack() {
        click("cm3-hide-remove");
        click("cm3-add");
        click("cm3-show");
        rightClick(page.locator("#cm3-target"));
        pick("cm3 item");
        assertThat(page.locator("#cm3-clicked")).hasText("clicked=cm3");
    }

    @Test
    void cm4_itemAddedAndCheckedWhileHidden() {
        int from = since();
        click("cm4-hide-add");
        assertFalse(sent(from, "SECRET-CM4"), "sent while hidden");
        click("cm4-show");
        rightClick(page.locator("#cm4-target"));
        Locator added = menuItem("SECRET-CM4 added").first();
        assertThat(added).isVisible();
        assertThat(added).hasAttribute("menu-item-checked", "");
        pick("SECRET-CM4 added");
        // clicking a checkable item toggles it before the listener runs
        assertThat(page.locator("#cm4-clicked"))
                .hasText("clicked=added false");
    }

    @Test
    void cm5_gridContextMenuHiddenFromStart() {
        assertFalse(sentSoFar("SECRET-CM5"), "sent while hidden");
        click("cm5-show");
        rightClick(page.locator("#cm5-grid > vaadin-grid-cell-content")
                .filter(new Locator.FilterOptions().setHasText("cm5-row-2"))
                .first());
        pick("SECRET-CM5 item");
        assertThat(page.locator("#cm5-clicked")).hasText("clicked=cm5-row-2");
    }
}
