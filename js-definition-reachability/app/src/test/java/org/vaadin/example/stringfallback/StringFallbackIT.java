package org.vaadin.example.stringfallback;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.assertions.PlaywrightAssertions;

/**
 * Checks vaadin/flow#27884 on {@link StringFallbackView}: calls of JavaScript
 * definitions that the production bundle lacks.
 * <p>
 * What each case expects depends on how the server was started:
 * <ul>
 * <li>{@code -Dit.csp=off}: a call that can run without the bundle works, and
 * its JavaScript is in the UIDL response. Definitions with an import or an
 * execution context still fail. The server does not log the "not included"
 * error for the definitions that run as strings.</li>
 * <li>{@code -Dit.csp=warn} or {@code strict}: getting an implementation of a
 * definition that the bundle lacks throws an {@code IllegalStateException}
 * on the server (Legioth: warn behaves like strict, and fail as early as
 * possible). The view catches it and shows it as the result, so nothing is
 * sent and the server log has no "not included" error for it. Since
 * vaadin/flow#28104 this includes the {@code @DomEvent}/{@code @EventData}
 * case (SN6): adding the listener throws, and no DOM listener is left
 * behind.</li>
 * <li>{@code -Puses-fix} (any CSP mode): the bundle has everything, every call
 * works through it, and no JavaScript is sent.</li>
 * </ul>
 * Cases S13 and the parent half of S12 use functions that the bundle has, so
 * they work in every mode.
 * <p>
 * The snippet cases (SN*) expect the final design of #27884 (Legioth: all
 * features with string counterparts fall back too). vaadin/flow#27885 does not
 * cover them yet, so with {@code off} they fail on it. vaadin/flow#28104 sends
 * them as strings with {@code off}. SN10-SN13 check that change in more
 * detail: variadic snippets, {@code this} in a snippet, and snippets whose
 * JavaScript does not compile (SN12, SN13: never in the bundle, not even with
 * {@code uses-fix}, so they behave like S15: they work exactly when the CSP
 * mode is {@code off}). S15, SN12 and SN13 run only with the profile
 * {@code prod-only}, which the add-on must be built with too
 * (they stop Vite in development mode).
 * <p>
 * Run with {@code mvn clean -Pit verify -Dit.test=StringFallbackIT
 * -Dit.csp=off [-Puses-fix] [-Pprod-only]}.
 */
class StringFallbackIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");
    private static final Path SERVER_LOG = Path
            .of(System.getProperty("it.serverLog", "target/server.log"));
    private static final boolean USES_FIX = Boolean.getBoolean("it.usesFix");
    private static final String CSP = System.getProperty("it.csp", "strict");
    private static final boolean DEV_MODE = Boolean.getBoolean("it.devMode");
    private static final boolean REQUIRES_BUNDLE = Boolean
            .getBoolean("it.requiresBundle");
    private static final boolean PROD_ONLY = Boolean
            .getBoolean("it.prodOnly");

    /** CSP off and the bundle lacks the definitions. */
    private static final boolean STRING_MODE = "off".equals(CSP) && !USES_FIX;

    /** CSP warn or strict and the bundle lacks the definitions. */
    private static final boolean REFUSED = !"off".equals(CSP) && !USES_FIX;

    private static final String NOT_INCLUDED = " declares JavaScript that was"
            + " not included when creating the production bundle";
    private static final String NOT_RUN = "Not run";

    /**
     * The definition whose implementation each case gets first among those
     * that the bundle lacks, so the one named by the exception.
     */
    private static final Map<String, String> FIRST_MISSING = Map.ofEntries(
            Map.entry("s9", "UnbundledPageJs"),
            Map.entry("s12", "UnbundledChildJs"),
            Map.entry("s15", "UnbundledUrlImportJs"),
            Map.entry("s15b", "UnbundledUrlImportIgnoredJs"),
            Map.entry("n1", "UnbundledImportJs"),
            Map.entry("n2", "UnbundledImportChildJs"),
            Map.entry("n3", "UnbundledContextJs"),
            Map.entry("r1", "UnbundledRequiresBundleJs"),
            Map.entry("sn1", "UnbundledSnippets"),
            Map.entry("sn2", "UnbundledSnippets"),
            // BundledCallerJs is in the bundle, the snippet is not
            Map.entry("sn3", "UnbundledSnippets"),
            Map.entry("sn5", "UnbundledSnippets"),
            // ComponentEventBus checks the event type (vaadin/flow#28104)
            Map.entry("sn6", "UnbundledKeyEvent"),
            Map.entry("sn9", "UnbundledStaticSnippets"),
            Map.entry("sn10a", "UnbundledSnippets"),
            Map.entry("sn10b", "UnbundledSnippets"),
            Map.entry("sn10c", "UnbundledSnippets"),
            Map.entry("sn10d", "UnbundledSnippets"),
            Map.entry("sn11", "UnbundledSnippets"),
            Map.entry("sn12", "UnbundledBrokenSnippets"),
            Map.entry("sn13a", "UnbundledBrokenSnippets"),
            Map.entry("sn13b", "UnbundledBrokenSnippets"));

    private static Playwright playwright;
    private static Browser browser;

    private BrowserContext context;
    private Page page;
    private final List<String> consoleErrors = new ArrayList<>();
    private final List<String> consoleWarnings = new ArrayList<>();
    private final List<String> uidl = new ArrayList<>();

    @BeforeAll
    static void launchBrowser() {
        Assumptions.assumeFalse(DEV_MODE,
                "The fallback is for production mode only");
        playwright = Playwright.create(new Playwright.CreateOptions()
                .setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")));
        browser = playwright.chromium()
                .launch(new BrowserType.LaunchOptions().setChannel("chrome"));
        PlaywrightAssertions.setDefaultAssertionTimeout(5000);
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
        // In production mode the Flow client logs to the browser console only
        // with this flag, and SN6 and SN12 check what it logs
        context.addInitScript(
                "localStorage.setItem('vaadin.browserLog', 'true');");
        page = context.newPage();
        page.onConsoleMessage(message -> {
            if ("error".equals(message.type())) {
                consoleErrors.add(message.text());
            } else if ("warning".equals(message.type())) {
                consoleWarnings.add(message.text());
            }
        });
        page.onPageError(error -> consoleErrors.add("page error: " + error));
        page.onResponse(response -> {
            if (response.url().contains("v-r=uidl")) {
                try {
                    // Undo the escapes of JSON that the markers may contain
                    uidl.add(response.text().replace("\\u0027", "'")
                            .replace("\\u003c", "<").replace("\\u003e", ">")
                            .replace("\\u0026", "&"));
                } catch (RuntimeException e) {
                    // The page may close before the body is read
                }
            }
        });
        if (USES_FIX) {
            // @Uses is on UsesFixView, so the modules of the imports load
            // with that view (#27821): open it first, then go to the cases
            // inside the application
            page.navigate(BASE_URL + "/uses-fix");
            page.getByText("Calls, snippets and refusals").click();
        } else {
            page.navigate(BASE_URL + "/string-fallback");
        }
        assertThat(page.locator("#s1-run")).isVisible();
    }

    @AfterEach
    void closePage() {
        if (!consoleErrors.isEmpty()) {
            System.out.println("Browser console errors: " + consoleErrors);
        }
        context.close();
    }

    // Calls that can run without the bundle

    @Test
    void s1_stringArgumentIsData() {
        definitionCall("s1", "'S1:' + $0", "S1:it's \"quoted\" </script> ${x} ä");
    }

    @Test
    void s2_noArguments() {
        definitionCall("s2", "'S2:no-args'", "S2:no-args");
    }

    @Test
    void s3_varargs() {
        definitionCall("s3a", "'S3:' + $0", "S3:p:2:a|b");
        definitionCall("s3b", "'S3:' + $0", "S3:p:0:");
    }

    @Test
    void s4_typedResult() {
        definitionResult("s4", "return $0 * 2", "S4:42");
    }

    @Test
    void s4b_recordResult() {
        definitionResult("s4b", "name: 'S4b:'", "S4b:abc:3");
    }

    @Test
    void s5_await() {
        definitionResult("s5", "return 'S5:awaited'", "S5:awaited");
    }

    @Test
    void s6_errorReachesServer() {
        run("s6");
        if (expectWorks()) {
            assertThat(result("s6"))
                    .hasText(Pattern.compile("^error: .*S6:failure x"));
        } else {
            assertThrown("s6");
        }
        assertSent("throw new Error('S6:failure", STRING_MODE);
    }

    @Test
    void s7_shorthand() {
        run("s7");
        if (expectWorks()) {
            assertThat(target("s7")).hasText("S7:prepended");
        } else {
            assertThrown("s7");
            // The case empties the target before it gets the implementation
            assertThat(target("s7")).hasText("");
        }
        assertSent("this.prepend", STRING_MODE);
    }

    @Test
    void s8_elementArgument() {
        definitionCall("s8a", "'S8:' + ($0", "S8:s8a-label");
        definitionCall("s8b", "'S8:' + ($0", "S8:null");
    }

    @Test
    void s9_pageCallThis() {
        // The bundled function is strict code, so a page call gets null as
        // `this`. A string must behave the same
        definitionCall("s9", "'S9:' + (this", "S9:null");
    }

    @Test
    void s10_trailingLineComment() {
        definitionCall("s10", "S10: trailing comment", "S10:commented");
    }

    @Test
    void s11_twoCallsInOneRoundTrip() {
        definitionCall("s11", "'S11:' +", "S11:2");
        run("s11");
        if (expectWorks()) {
            assertThat(target("s11")).hasText("S11:4");
        }
    }

    @Test
    void s12_subInterfaceOfBundledDefinition() {
        definitionCall("s12", "'S12:' +", "S12:from-parent");
        // The inherited method always uses the bundled function
        assertSent("S12-parent:", false);
    }

    @Test
    void s13_sameJavaScriptAsBundled() {
        run("s13");
        // The bundle has the function, so this works in every mode
        assertThat(target("s13")).hasText("S13:twin");
        assertSent("'S13:' + $0", false);
        assertNotReported("UnbundledTwinJs");
    }

    @Test
    void s15_absoluteImport() {
        // Never bundled, not even with uses-fix: a bundled import() of an
        // absolute URL stops the build (profile bundled-url-import). So it
        // works exactly when the CSP mode allows strings. In the add-on
        // profile prod-only, because it stops Vite in development mode
        assumeProdOnly();
        urlImport("s15", "S15:probe");
    }

    @Test
    void s15b_absoluteImportViteIgnore() {
        // The same with /* @vite-ignore */, which Vite accepts, so it is in
        // the default build
        urlImport("s15b", "S15b:probe");
    }

    private void urlImport(String id, String expected) {
        boolean off = "off".equals(CSP);
        run(id);
        if (off) {
            assertThat(target(id)).hasText(expected);
        } else {
            assertThrown(id);
        }
        assertSent("'" + expected.substring(0, expected.indexOf(':') + 1)
                + "' + module", off);
    }

    @Test
    void s16_relativeImport() {
        // Only the build resolves a ./ path, so sent as a string it fails in
        // the browser, as vaadin/flow#27885 documents
        run("s16");
        if (USES_FIX) {
            assertThat(target("s16")).hasText("S16:loaded");
        } else if (STRING_MODE) {
            assertStaysNotRun("s16");
        } else {
            assertThrown("s16");
        }
        assertSent("'S16:loaded'", STRING_MODE);
    }

    @Test
    void definitionsThatRunAsStringsAreNotReported() throws IOException {
        for (String id : List.of("s1", "s9", "s12")) {
            run(id);
            if (!expectWorks()) {
                assertThrown(id);
            }
        }
        page.waitForTimeout(1000);
        // Run as strings, from the bundle, or thrown: never logged
        for (String name : List.of("UnbundledJs", "UnbundledPageJs",
                "UnbundledChildJs")) {
            assertNotReported(name);
        }
    }

    // Definitions that always need the bundle

    @Test
    void n1_import() {
        refusedCall("n1", "unbundledMark('N1:')", "N1:imported", "UnbundledImportJs");
    }

    @Test
    void n2_parentWithImport() {
        refusedCall("n2", "'N2:plain'", "N2:plain", "UnbundledImportChildJs");
    }

    @Test
    void n3_executionContext() {
        refusedCall("n3", "'N3:plain'", "N3:plain", "UnbundledContextJs");
    }

    @Test
    void r1_requiresBundle() {
        // vaadin/flow#27889, profile requires-bundle (not with uses-fix)
        Assumptions.assumeTrue(REQUIRES_BUNDLE,
                "Needs the add-on and the app built with -Prequires-bundle");
        refusedCall("r1", "'R1:' + 'bundled'", "R1:bundled",
                "UnbundledRequiresBundleJs");
    }

    // Snippets (not in vaadin/flow#27885)

    @Test
    void sn1_filterSnippet() {
        run("sn1");
        if (REFUSED) {
            assertThrown("sn1");
        } else {
            target("sn1").press("y");
            target("sn1").press("x");
            if (expectWorks()) {
                assertThat(result("sn1")).hasText("SN1:keydown");
            } else {
                assertStaysEmpty("sn1");
            }
        }
        assertSent("return event.key === $0", STRING_MODE);
    }

    @Test
    void sn2_eventDataSnippet() {
        run("sn2");
        if (REFUSED) {
            assertThrown("sn2");
        } else {
            target("sn2").press("k");
            if (expectWorks()) {
                assertThat(result("sn2")).hasText("SN2:k:data");
            } else {
                assertStaysEmpty("sn2");
            }
        }
        assertSent("'SN2:' + event.key", STRING_MODE);
    }

    @Test
    void sn3_snippetToBundledCall() {
        definitionCall("sn3", "'SN3:' + $0", "SN3:bundled-call:B-call");
    }

    @Test
    void sn4_snippetToUnbundledCall() {
        definitionCall("sn4", "'SN3:' + $0", "SN3:unbundled-call:S-call");
    }

    @Test
    void sn5_initializerSnippet() {
        definitionCall("sn5", "'SN5:' + $0", "SN5:initialized");
    }

    @Test
    void sn6_annotationFilterAndEventData() {
        run("sn6");
        if (REFUSED) {
            // vaadin/flow#28104: with warn and strict, addListener throws,
            // before it adds the DOM listener. Before, it only logged, and the
            // listener worked with warn (report-only header) and failed in
            // the browser with strict
            assertThrown("sn6");
            target("sn6").press("u");
            page.waitForTimeout(1000);
            assertThrown("sn6");
        } else {
            target("sn6").press("a");
            target("sn6").press("u");
            assertThat(result("sn6")).hasText("SN6:SN7:u");
        }
        // The filter is the key of the listener settings, so it is in a UIDL
        // response exactly when the DOM listener was added: no listener is
        // left behind when addListener throws
        assertSent("/* SN6: */", !REFUSED);
        if (STRING_MODE) {
            // vaadin/flow#28104: sent as plain expressions, so the client
            // does not warn that the bundle lacks them, and the server logs
            // nothing (DomEvent Javadoc)
            assertNoConsoleMessage(consoleWarnings,
                    "No JavaScript in the bundle for the @EventData value or @DomEvent filter");
            assertNotReported("UnbundledKeyEvent");
        }
    }

    @Test
    void sn8_staticFieldSnippet() {
        // A snippet kept in a static field, the pattern that the
        // DomEventData Javadoc shows
        run("sn8");
        if (expectWorks()) {
            assertThat(target("sn8")).hasText("SN8:in-request");
        } else {
            // JsSnippets.of does not throw, so the static initializer works.
            // Using the snippet throws a plain exception, every time, and the
            // class stays usable (vaadin/flow#27885 5092e69f5c)
            Pattern thrown = Pattern.compile(
                    "^thrown: IllegalStateException: com\\.acme\\.addon"
                            + "\\.unbundled\\.UnbundledStaticSnippets declares"
                            + ".* / cause: none$");
            assertThat(result("sn8")).hasText(thrown);
            run("sn8");
            page.waitForTimeout(1000);
            assertThat(result("sn8")).hasText(thrown);
            assertStaysNotRun("sn8");
        }
    }

    @Test
    void sn9_staticFieldSnippetInitializedOutsideRequest() throws IOException {
        run("sn9");
        if (expectWorks()) {
            assertThat(target("sn9")).hasText("SN8:outside");
        } else {
            // The class is initialized without a current VaadinService, but
            // the snippet is checked where it is used, during the request
            assertThrown("sn9");
            assertStaysNotRun("sn9");
            assertNotReported("UnbundledStaticSnippets");
        }
    }

    @Test
    void snippetsThatRunAsStringsAreNotReported() throws IOException {
        for (String id : List.of("sn1", "sn3", "sn6")) {
            run(id);
        }
        page.waitForTimeout(1000);
        if (REFUSED) {
            // The snippets throw, and since vaadin/flow#28104 so does the
            // @DomEvent/@EventData listener, which before was only logged
            assertThrown("sn1");
            assertThrown("sn3");
            assertThrown("sn6");
            assertNotReported("UnbundledSnippets");
            assertNotReported("UnbundledKeyEvent");
            return;
        }
        for (String name : List.of("UnbundledSnippets", "UnbundledKeyEvent")) {
            if (USES_FIX || STRING_MODE) {
                assertNotReported(name);
            } else {
                assertReported(name);
            }
        }
    }

    // Snippets sent as their source (vaadin/flow#28104)

    @Test
    void sn10_variadicSnippet() {
        // The source the server sends declares the last parameter as rest
        // parameter, as the bundled function does
        definitionCall("sn10a", "function ($0, ...$1)", "SN10:p:2:a|b:B-call");
        definitionCall("sn10b", "'SN10:' + $0", "SN10:p:0::B-call");
    }

    @Test
    void sn10c_spreadRestParameter() {
        // The form of SnippetView in the root app: the rest parameter $1
        // is an array, spread into a new array with $0
        definitionCall("sn10c", "'SN10c:' + [$0, ...$1]", "SN10c:p|a|b");
        definitionCall("sn10d", "'SN10c:' + [$0, ...$1]", "SN10c:p");
    }

    @Test
    void sn11_thisOfSnippet() {
        // The bundled function is strict code. Compiled from a string, the
        // snippet must be strict code too, so `this` stays undefined
        definitionCall("sn11", "'SN11:' + (this", "SN11:undefined");
    }

    @Test
    void sn12_eventDataThatDoesNotCompile() throws IOException {
        assumeProdOnly();
        // Never in the bundle, so it depends only on the CSP mode
        boolean off = "off".equals(CSP);
        run("sn12");
        if (off) {
            target("sn12").press("k");
            // The value that does not compile is null, and the event is
            // still sent, with the other value
            assertThat(result("sn12")).hasText("SN12:null/SN2:k:ok");
            assertConsoleMessage(consoleErrors,
                    "Could not compile the JavaScript of a snippet");
            // The server does not parse JavaScript, so nothing is logged
            assertNotReported("UnbundledBrokenSnippets");
        } else {
            assertThrown("sn12");
        }
        assertSent("'SN12:' + ;", off);
    }

    @Test
    void sn13a_functionThatDoesNotCompileNotCalled() {
        assumeProdOnly();
        boolean off = "off".equals(CSP);
        run("sn13a");
        if (off) {
            // Decoding the function does not throw, so a call that gets it
            // but does not call it works
            assertThat(target("sn13a")).hasText("SN13:decoded");
        } else {
            assertThrown("sn13a");
            assertStaysNotRun("sn13a");
        }
        assertSent("'SN13:' + ;", off);
    }

    @Test
    void sn13b_functionThatDoesNotCompileCalled() {
        assumeProdOnly();
        boolean off = "off".equals(CSP);
        run("sn13b");
        if (off) {
            // Calling it throws the error of compiling, which the call
            // catches
            assertThat(target("sn13b")).hasText("SN13:compile error");
        } else {
            assertThrown("sn13b");
            assertStaysNotRun("sn13b");
        }
        assertSent("'SN13:' + ;", off);
    }

    // Helpers

    private static void assumeProdOnly() {
        Assumptions.assumeTrue(PROD_ONLY,
                "Needs the add-on and the app built with -Pprod-only");
    }

    private void assertConsoleMessage(List<String> messages, String text) {
        page.waitForTimeout(300);
        assertTrue(messages.stream().anyMatch(m -> m.contains(text)),
                "no browser console message with '" + text + "' in "
                        + messages);
    }

    private void assertNoConsoleMessage(List<String> messages, String text) {
        page.waitForTimeout(300);
        assertFalse(messages.stream().anyMatch(m -> m.contains(text)),
                "browser console message with '" + text + "' in "
                        + messages);
    }

    /** Whether a call that can run without the bundle must work. */
    private static boolean expectWorks() {
        return USES_FIX || STRING_MODE;
    }

    private void definitionCall(String id, String marker, String expected) {
        run(id);
        if (expectWorks()) {
            assertThat(target(id)).hasText(expected);
        } else if (REFUSED) {
            assertThrown(id);
            assertStaysNotRun(id);
        } else {
            // Snippets with off: not covered by vaadin/flow#27885 yet
            assertStaysNotRun(id);
        }
        assertSent(marker, STRING_MODE);
    }

    private void definitionResult(String id, String marker, String expected) {
        run(id);
        if (expectWorks()) {
            assertThat(result(id)).hasText(expected);
        } else {
            assertThrown(id);
        }
        assertSent(marker, STRING_MODE);
    }

    private void refusedCall(String id, String marker, String bundledText,
            String definition) {
        run(id);
        if (USES_FIX) {
            assertThat(target(id)).hasText(bundledText);
            assertNotReported(definition);
        } else if (REFUSED) {
            assertThrown(id);
            assertStaysNotRun(id);
            assertNotReported(definition);
        } else {
            // off: sent as usual, logged, and fails in the browser
            assertStaysNotRun(id);
            assertReported(definition);
        }
        assertSent(marker, false);
    }

    /**
     * Clicks Run. The case either calls the JavaScript, or fails on the
     * server before it calls anything, and the view shows the exception.
     */
    private void run(String id) {
        page.locator("#" + id + "-run").click();
        assertThat(page.locator("#status:text-is('called " + id + "'), #"
                + id + "-result:text-matches('^failed: ')").first())
                .isVisible();
    }

    private Locator target(String id) {
        return page.locator("#" + id + "-target");
    }

    private Locator result(String id) {
        return page.locator("#" + id + "-result");
    }

    private void assertStaysNotRun(String id) {
        page.waitForTimeout(1000);
        assertThat(target(id)).hasText(NOT_RUN);
    }

    /**
     * Getting the implementation threw on the server (vaadin/flow#27885),
     * naming the definition that the bundle lacks.
     */
    private void assertThrown(String id) {
        String name = FIRST_MISSING.getOrDefault(id, "UnbundledJs");
        // Playwright runs the pattern as a JavaScript regular expression,
        // which has no \Q...\E, so no Pattern.quote
        assertThat(result(id)).hasText(Pattern.compile(
                ("^failed: java.lang.IllegalStateException: "
                        + "com.acme.addon.unbundled." + name + NOT_INCLUDED)
                        .replace(".", "\\.")));
    }

    private void assertStaysEmpty(String id) {
        page.waitForTimeout(1000);
        assertThat(result(id)).hasText("");
    }

    private void assertSent(String marker, boolean expected) {
        page.waitForTimeout(300);
        boolean sent = uidl.stream().anyMatch(body -> body.contains(marker));
        assertEquals(expected, sent, "JavaScript with '" + marker
                + "' in a UIDL response (" + CSP + ", usesFix " + USES_FIX
                + ")");
    }

    private void assertReported(String simpleName) {
        String line = reportLine(simpleName);
        assertTrue(line != null, "no '" + NOT_INCLUDED + "' error for "
                + simpleName + " in " + SERVER_LOG);
        assertTrue(line.contains("ERROR"), line);
    }

    private void assertNotReported(String simpleName) {
        String line = reportLine(simpleName);
        assertFalse(line != null, "unexpected error: " + line);
    }

    private static String reportLine(String simpleName) {
        try {
            String needle = "com.acme.addon.unbundled." + simpleName
                    + NOT_INCLUDED;
            return Files.readAllLines(SERVER_LOG).stream()
                    .filter(line -> line.contains(needle)).findFirst()
                    .orElse(null);
        } catch (IOException e) {
            throw new AssertionError("can not read " + SERVER_LOG, e);
        }
    }
}
