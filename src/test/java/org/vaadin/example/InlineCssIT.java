package org.vaadin.example;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks where CSS imported with {@code ?inline} is applied
 * (vaadin/flow#28210).
 */
class InlineCssIT {

    private static final String RED = "rgb(255, 0, 0)";
    private static final String BLACK = "rgb(0, 0, 0)";
    /** The first request may wait for the frontend build. */
    private static final double TIMEOUT_MS = 120_000;

    private static Playwright playwright;
    private static Browser browser;

    @BeforeAll
    static void openBrowser() {
        playwright = Playwright.create();
        browser = playwright.chromium().launch();
    }

    @AfterAll
    static void closeBrowser() {
        playwright.close();
    }

    /** CSS used only with ?inline must stay inside the component. */
    @ParameterizedTest
    @ValueSource(strings = { "issue", "typescript", "nested" })
    void onlyInline_notAppliedToDocument(String route) {
        try (Page page = open(route)) {
            assertEquals(RED, color(page.locator("#component p")),
                    "inside the component");
            assertEquals(BLACK, color(page.locator("#outside")),
                    "outside the component");
        }
    }

    /** CSS that is also imported without ?inline must stay global. */
    @ParameterizedTest
    @ValueSource(strings = { "plain-then-inline", "inline-then-plain",
            "css-import" })
    void inlineAndGlobal_appliedToBoth(String route) {
        try (Page page = open(route)) {
            assertEquals(RED, color(page.locator("#component p")),
                    "inside the component");
            assertEquals(RED, color(page.locator("#outside")),
                    "outside the component");
        }
    }

    @Test
    void plain_appliedToDocument() {
        try (Page page = open("plain")) {
            assertEquals(RED, color(page.locator("#outside")),
                    "outside the component");
        }
    }

    /** CSS in the themes folder, imported with ?inline and not used. */
    @Test
    void unusedTheme_notAppliedToDocument() {
        try (Page page = open("unused-theme")) {
            assertEquals(BLACK, color(page.locator("#outside")),
                    "outside the component");
        }
    }

    private static Page open(String route) {
        Page page = browser.newPage();
        page.setDefaultTimeout(TIMEOUT_MS);
        page.setDefaultNavigationTimeout(TIMEOUT_MS);
        page.navigate(System.getProperty("it.base.url",
                "http://localhost:8080/") + route);
        page.locator("#component p").waitFor();
        return page;
    }

    private static String color(Locator locator) {
        return (String) locator
                .evaluate("element => getComputedStyle(element).color");
    }
}
