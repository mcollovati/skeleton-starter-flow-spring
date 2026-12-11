package org.vaadin.example.snippetimports;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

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
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.assertions.PlaywrightAssertions;

/**
 * Checks vaadin/flow#27853 ({@code @JsDefinitionImport} on
 * {@code JsSnippets}) in the production bundle that {@code optimizeBundle}
 * makes, under strict CSP. See {@link SnippetImportView},
 * {@link SnippetMissingModuleView} and {@link SnippetOtherView}.
 * <p>
 * Run with {@code mvn clean -Pit verify -pl app}, like {@code ImportIT}.
 * In development mode (the dev bundle), start the application with
 * {@code mvn spring-boot:run -pl app} and run
 * {@code mvn -Pit failsafe:integration-test -pl app -Dit.test=SnippetImportIT -Dit.devMode=true}.
 */
class SnippetImportIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");
    private static final Path DEFINITIONS = Path
            .of("src/main/frontend/generated/vaadin-js-definitions.js");
    private static final Path BUILD = Path
            .of("target/classes/META-INF/VAADIN/webapp/VAADIN/build");
    private static final boolean DEV_MODE = Boolean
            .getBoolean("it.devMode");
    private static final String NOT_LOADED = "app-snippet-other.js is not"
            + " loaded";

    private static Playwright playwright;
    private static Browser browser;
    // Route -> why it does not load. Filled once in @BeforeAll, so that a
    // view that can not be shown (on rc4 the views fail in their static
    // initializer, they need vaadin/flow#27853) fails each test at once,
    // instead of waiting 30 s for an element in every test
    private static final Map<String, String> BROKEN_ROUTES = new HashMap<>();

    private BrowserContext context;
    private Page page;
    private final List<String> consoleErrors = new ArrayList<>();
    private final List<String> cspViolations = new ArrayList<>();

    @BeforeAll
    static void launchBrowser() {
        playwright = Playwright.create(new Playwright.CreateOptions()
                .setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")));
        browser = playwright.chromium()
                .launch(new BrowserType.LaunchOptions().setChannel("chrome"));
        PlaywrightAssertions.setDefaultAssertionTimeout(5000);
        checkRouteLoads("/snippet-imports", "#n1-run");
        checkRouteLoads("/snippet-missing-module", "#m1-run");
    }

    private static void checkRouteLoads(String route, String selector) {
        try (BrowserContext probe = browser.newContext()) {
            Page page = probe.newPage();
            page.navigate(BASE_URL + route);
            Locator ready = page.locator(selector);
            // Stop at the error page that Vaadin shows for an exception
            Locator error = page.getByText(
                    "There was an exception while trying to navigate");
            try {
                ready.or(error).first().waitFor(
                        new Locator.WaitForOptions().setTimeout(20000));
            } catch (PlaywrightException e) {
                // neither shown: reported below
            }
            if (!ready.isVisible()) {
                String text = page.locator("body").innerText().strip()
                        .replaceAll("\\s+", " ");
                BROKEN_ROUTES.put(route, route + " does not show " + selector
                        + " (needs vaadin/flow#27853?). The page shows: "
                        + text.substring(0, Math.min(300, text.length())));
                System.out.println(BROKEN_ROUTES.get(route));
            }
        }
    }

    private static void assertRouteLoads(String route) {
        String broken = BROKEN_ROUTES.get(route);
        if (broken != null) {
            fail(broken);
        }
    }

    @AfterAll
    static void closeBrowser() {
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void openPage() {
        context = browser.newContext();
        page = context.newPage();
        page.onConsoleMessage(message -> {
            if ("error".equals(message.type())) {
                consoleErrors.add(message.text());
                if (message.text().contains("Content Security Policy")) {
                    cspViolations.add(message.text());
                }
            }
        });
        page.onPageError(error -> consoleErrors.add("page error: " + error));
    }

    @AfterEach
    void closePage() {
        assertEquals(List.of(), cspViolations, "CSP violations");
        context.close();
    }

    private void open() {
        assertRouteLoads("/snippet-imports");
        page.navigate(BASE_URL + "/snippet-imports");
        page.locator("#n1-run").waitFor();
    }

    private Locator run(String id) {
        open();
        return click(id);
    }

    private Locator click(String id) {
        page.locator("#" + id + "-run").click();
        return box(id);
    }

    private Locator box(String id) {
        return page.locator("#" + id + "-box");
    }

    private Locator result(String id) {
        return page.locator("#" + id + "-result");
    }

    private Object eval(String expression) {
        return page.evaluate(expression);
    }

    private void assertNoConsoleErrors() {
        page.waitForTimeout(300);
        assertEquals(List.of(), consoleErrors, "the browser logged errors");
    }

    @Test
    void n1_defaultAndNamedExport() {
        assertThat(run("n1")).hasText("[ONE TWO]");
        assertNoConsoleErrors();
    }

    @Test
    void n2_namespace() {
        assertThat(run("n2")).hasText("label: two label-1 label-default");
        assertNoConsoleErrors();
    }

    @Test
    void n3_eventData() {
        open();
        box("n3").click();
        assertThat(result("n3")).hasText("event data [click:x]");
        assertNoConsoleErrors();
    }

    @Test
    void n4_filter() {
        open();
        box("n4").click();
        page.waitForTimeout(500);
        assertThat(result("n4")).hasText("events 0");
        click("n4");
        assertThat(box("n4")).hasAttribute("data-mode", "on");
        box("n4").click();
        assertThat(result("n4")).hasText("events 1");
        assertNoConsoleErrors();
    }

    @Test
    void n5_thisAndArguments() {
        assertThat(run("n5")).hasText("n5-box 2 [five]");
        assertNoConsoleErrors();
    }

    @Test
    void n6_localConstHidesImport() {
        assertThat(run("n6")).hasText("local:[six]");
        assertNoConsoleErrors();
    }

    @Test
    void n7_inheritedAndOwnImports() {
        Locator box = run("n7");
        assertThat(box).hasText("{seven}");
        assertThat(result("n7")).hasText("value [SEVEN X]");
        assertNoConsoleErrors();
    }

    @Test
    void n8_npmPackage() {
        run("n8");
        assertThat(page.locator("#n8-box i.lit")).hasText("eight");
        assertNoConsoleErrors();
    }

    @Test
    void n9_sameModuleForInvokerAndSnippet() {
        assertThat(run("n9")).hasText("count 2");
        assertEquals(1, eval("window.appCounterLoads"));
        assertNoConsoleErrors();
    }

    @Test
    void n10_missingExportFailsInBrowser() {
        run("n10");
        assertThat(result("n10")).hasText(
                Pattern.compile("^failed: TypeError: .* is not a function$"));
    }

    @Test
    void n11_attachedInTheFirstResponse() {
        open();
        assertThat(box("n11")).hasText("ATTACH NOW!");
        assertThat(click("n11")).hasText("AGAIN NOW!");
        assertNoConsoleErrors();
    }

    @Test
    void n11_attachedAfterRouterNavigation() {
        page.navigate(BASE_URL + "/imports");
        page.locator("#i1-run").waitFor();
        assertRouteLoads("/snippet-imports");
        page.locator("a[href='snippet-imports']").click();
        assertThat(box("n11")).hasText("ATTACH NOW!");
        assertNoConsoleErrors();
    }

    @Test
    void modulesLoadWithTheViewAndOnce() {
        open();
        // With #27821 a module loads with the views that reach it
        assertEquals(1, eval("window.acmeFormatLoads"),
                "acme-format.js not loaded with the view");
        assertEquals(1, eval("window.acmeLabelLoads"),
                "acme-label.js not loaded with the view");
        // Development mode registers every module at startup
        assertEquals(DEV_MODE ? 1 : null, eval("window.appSnippetOtherLoads"),
                "app-snippet-other.js loaded by a view that does not reach it");
        click("n1");
        click("n7");
        assertThat(result("n7")).hasText("value [SEVEN X]");
        assertEquals(1, eval("window.acmeFormatLoads"));
        assertNoConsoleErrors();
    }

    @Test
    void y1_parameterHidesImportRefused() {
        assertRefused("y1", ".*ParameterHidesImportJs has echo called with"
                + " shout, which @JsDefinitionImport also declares.*");
    }

    @Test
    void y2_eventParameterHidesImportRefused() {
        assertRefused("y2", ".*EventParameterHidesImportJs has shouted called"
                + " with element, which @JsDefinitionImport also declares.*");
    }

    @Test
    void y3_noNamesRefused() {
        assertRefused("y3", ".*NoNamesSnippetJs has @JsDefinitionImport\\(from"
                + " = \"./app-format.js\"\\) with no names to import.*");
    }

    @Test
    void y4_importOnInterfaceWithoutMethodsRefused() {
        assertRefused("y4", ".*ImportOnEmptySnippetJs.*");
    }

    private void assertRefused(String id, String message) {
        run(id);
        assertThat(result(id)).hasText(Pattern
                .compile("^refused: IllegalArgumentException: " + message));
        System.out.println(id + ": " + result(id).textContent());
    }

    @Test
    void m_moduleOfAnotherRoute() {
        checkModuleOfAnotherRoute(false);
    }

    /**
     * The same with {@code vaadin.browserLog}, so that the client logs to
     * the console in production mode too.
     */
    @Test
    void m_moduleOfAnotherRouteWithBrowserLog() {
        page.addInitScript(
                "localStorage.setItem('vaadin.browserLog', 'true')");
        checkModuleOfAnotherRoute(true);
    }

    private void checkModuleOfAnotherRoute(boolean browserLog) {
        assumeFalse(DEV_MODE, "development mode registers every module");
        assertRouteLoads("/snippet-missing-module");
        page.navigate(BASE_URL + "/snippet-missing-module");
        page.locator("#m1-run").waitFor();
        assertEquals(null, eval("window.appSnippetOtherLoads"));

        // M1: the snippet given to a call
        page.locator("#m1-run").click();
        assertThat(page.locator("#m1-result"))
                .hasText(Pattern.compile("^failed: .*" + NOT_LOADED + ".*"));
        // M2: the event is sent with null
        page.locator("#m2-box").click();
        assertThat(page.locator("#m2-result")).hasText("event 1: null");
        // M3: the filter has no value, so the event is not sent
        page.locator("#m3-box").click();
        page.waitForTimeout(500);
        assertThat(page.locator("#m3-result")).hasText("events 0");
        System.out.println("M1 before /snippet-other: "
                + page.locator("#m1-result").textContent());
        System.out.println("Browser console before /snippet-other: "
                + consoleErrors);
        // The client logs only with vaadin.browserLog in production mode
        assertEquals(browserLog,
                consoleErrors.stream()
                        .anyMatch(error -> error.contains(NOT_LOADED)),
                "console errors: " + consoleErrors);

        // The router shows /snippet-other, which loads its chunk
        page.locator("#other").click();
        assertThat(page.locator("#other-status")).hasText("mark:other");
        assertEquals(1, eval("window.appSnippetOtherLoads"));
        page.locator("#back").click();
        page.locator("#m1-run").waitFor();

        consoleErrors.clear();
        page.locator("#m1-run").click();
        assertThat(page.locator("#m1-result")).hasText("value mark:one");
        page.locator("#m2-box").click();
        assertThat(page.locator("#m2-result")).hasText("event 1: mark:click");
        page.locator("#m3-box").click();
        assertThat(page.locator("#m3-result")).hasText("events 1");
        assertNoConsoleErrors();
    }

    @Test
    void m_devModeRegistersEveryModule() {
        assumeTrue(DEV_MODE, "development mode only");
        assertRouteLoads("/snippet-missing-module");
        page.navigate(BASE_URL + "/snippet-missing-module");
        page.locator("#m1-run").click();
        assertThat(page.locator("#m1-result")).hasText("value mark:one");
        page.locator("#m2-box").click();
        assertThat(page.locator("#m2-result")).hasText("event 1: mark:click");
        page.locator("#m3-box").click();
        assertThat(page.locator("#m3-result")).hasText("events 1");
        assertNoConsoleErrors();
    }

    @Test
    void m_otherRouteOpenedDirectly() {
        page.navigate(BASE_URL + "/snippet-other");
        assertThat(page.locator("#other-status")).hasText("mark:other");
        assertNoConsoleErrors();
    }

    @Test
    void bundleCarriesOnlyReachedSnippetImports() throws IOException {
        assumeFalse(DEV_MODE, "production bundle only");
        String definitions = Files.readString(DEFINITIONS);
        assertFalse(definitions.contains("unusedSnippetMarker"),
                "unreached UnusedSnippetImportJs in the definitions");
        assertFalse(buildContains("acme-unused-snippet-import"),
                "unreached acme-unused-snippet-import.js in the build");
        assertTrue(buildContains("appSnippetOtherLoads"),
                "app-snippet-other.js not in the build");
    }

    private static boolean buildContains(String text) throws IOException {
        try (Stream<Path> files = Files.walk(BUILD)) {
            return files.filter(Files::isRegularFile)
                    .filter(file -> file.toString().endsWith(".js"))
                    .anyMatch(file -> {
                        try {
                            return Files.readString(file).contains(text);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
    }
}
