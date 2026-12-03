package org.vaadin.example;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.vaadin.example.security.Cases;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitForSelectorState;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Checks the cases of vaadin/flow#27612 in development mode, against an
 * application that is already running with {@code spring-boot:run} (dev
 * bundle, no Vite). Skipped unless {@code -Dit.devMode=true}, so the
 * production runs of {@code -Pit verify} ignore it. See README.md.
 */
public class CspDevModeIT {

    private static final String CASE = System.getProperty("csp.case",
            Cases.VAADIN_ONLY);
    private static final String BASE = "http://localhost:"
            + System.getProperty("it.port", "8080");
    private static final String CSP = "Content-Security-Policy";
    private static final String CSP_REPORT_ONLY = "Content-Security-Policy-Report-Only";
    private static final Pattern SCRIPT_TAG = Pattern.compile("<script[^>]*>");
    private static final Pattern NONCE_ATTR = Pattern
            .compile(" nonce=\"([^\"]+)\"");
    private static final Pattern NONCE_SOURCE = Pattern
            .compile("'nonce-([^']+)'");

    private static final String VIOLATION_EVENTS = """
            window.cspViolations = [];
            document.addEventListener('securitypolicyviolation', e =>
                window.cspViolations.push([e.disposition, e.effectiveDirective,
                    e.blockedURI, e.sourceFile + ':' + e.lineNumber + ':'
                    + e.columnNumber, e.sample].join(' | ')));
            """;

    private static Playwright playwright;
    private static Browser browser;

    @BeforeAll
    static void startBrowser() {
        assumeTrue(Boolean.getBoolean("it.devMode"),
                "only with -Dit.devMode=true");
        playwright = Playwright.create();
        browser = playwright.chromium()
                .launch(new BrowserType.LaunchOptions().setHeadless(true));
        System.out.println("=== CSP case (development mode): " + CASE);
    }

    @AfterAll
    static void stopBrowser() {
        if (browser != null) {
            browser.close();
        }
        if (playwright != null) {
            playwright.close();
        }
    }

    @Test
    void headersAndNonce() throws Exception {
        HttpResponse<String> response = fetch("/");
        assertEquals(200, response.statusCode());
        List<String> enforced = response.headers().allValues(CSP);
        List<String> reportOnly = response.headers().allValues(CSP_REPORT_ONLY);
        Set<String> scriptNonces = scriptNonces(response.body());
        String nonceMeta = meta(response.body(), "csp-nonce-of-vaadin");
        String policyMeta = meta(response.body(), "csp-policy-of-vaadin");
        System.out.println("  / enforced=" + enforced + " reportOnly="
                + reportOnly + " scriptNonces=" + scriptNonces);
        System.out.println("  listener: nonce=" + nonceMeta + " policy="
                + policyMeta);

        switch (CASE) {
        case Cases.WARN_VAADIN_ONLY, Cases.WARN_REPORT_URI, Cases.VAADIN_ONLY,
                Cases.STRICT_REPORT_URI -> {
            // Since 07aa51f125: the report-only policy of Vaadin is sent in
            // development mode too, with its nonce on the scripts. Since
            // 48a5f90fe3 the strict mode does the same in development mode
            assertEquals(List.of(), enforced);
            assertEquals(List.of(policyMeta), reportOnly,
                    "the header is the policy the listener saw");
            assertEquals(Set.of(nonceMeta), scriptNonces);
            assertEquals(Set.of(nonceOf(reportOnly.get(0))), scriptNonces);
            assertEquals(
                    CASE.equals(Cases.WARN_REPORT_URI)
                            || CASE.equals(Cases.STRICT_REPORT_URI),
                    reportOnly.get(0)
                            .contains("report-uri " + Cases.REPORT_PATH));
        }
        case Cases.WARN_EXISTING_REPORT_ONLY,
                Cases.STRICT_EXISTING_REPORT_ONLY -> {
            // The header of the app is kept, the policy of Vaadin is not
            // sent and its nonce is not put on the scripts
            assertEquals(List.of(), enforced);
            assertEquals(List.of(ExistingHeaderFilter.REPORT_ONLY_POLICY),
                    reportOnly);
            assertEquals(Set.of("<none>"), scriptNonces);
            assertNotEquals("null", nonceMeta);
        }
        case Cases.WARN_EXISTING_ENFORCED, Cases.STRICT_EXISTING_ENFORCED -> {
            // In the strict mode, no IllegalStateException in development
            // mode: the report-only policy does not replace the header
            assertEquals(List.of(ExistingHeaderFilter.ENFORCED_POLICY),
                    enforced);
            assertEquals(List.of(policyMeta), reportOnly);
            assertEquals(Set.of(nonceMeta), scriptNonces);
        }
        case Cases.OFF_VAADIN_ONLY -> {
            assertEquals(List.of(), enforced);
            assertEquals(List.of(), reportOnly);
            assertEquals(Set.of("<none>"), scriptNonces);
            assertEquals("null", nonceMeta);
            assertEquals("null", policyMeta);
        }
        case Cases.CONFIGURER_WARN_REPORT_ONLY,
                Cases.CONFIGURER_REPORT_ONLY -> {
            // The provided nonce is put on the scripts in development mode
            // too, and Vaadin sends no policy of its own in any mode
            assertEquals(List.of(), enforced);
            assertEquals(1, reportOnly.size());
            assertEquals(Set.of(nonceOf(reportOnly.get(0))), scriptNonces);
            assertEquals("null", policyMeta);
        }
        case Cases.CONFIGURER_WARN, Cases.CONFIGURER -> {
            // For comparison: the enforced policy of the configurer
            assertEquals(1, enforced.size());
            assertEquals(List.of(), reportOnly);
            assertEquals(Set.of(nonceOf(enforced.get(0))), scriptNonces);
        }
        default -> throw new IllegalStateException(
                "No development mode expectations for " + CASE);
        }
    }

    @Test
    void runsInBrowser() throws Exception {
        try (BrowserContext context = browser.newContext()) {
            Page page = context.newPage();
            List<String> violations = new ArrayList<>();
            page.onConsoleMessage(message -> {
                if (message.text().contains("Content Security Policy")) {
                    violations.add(message.text());
                }
            });
            List<String> errors = new ArrayList<>();
            page.onPageError(e -> errors.add(e.split("\n")[0]));
            // The console message has no source; the event has the file and
            // line of the code that caused the violation
            page.addInitScript(VIOLATION_EVENTS);
            page.navigate(BASE + "/");
            boolean ran = clickRoundTrip(page);
            Object listenerScriptRan = page
                    .evaluate("() => window.listenerScriptRan === true");
            page.waitForTimeout(2000);
            Object devTools = page.evaluate(
                    "() => !!document.querySelector('vaadin-dev-tools')");
            // Set by the code of @vaadin/vaadin-usage-statistics when it
            // runs, which needs new Function unless Flow takes the code out
            // of its comment (vaadin/flow#27629)
            Object usageStats = page.evaluate(
                    "() => !!(window.Vaadin && window.Vaadin.usageStatsChecker)");
            System.out.println("  in browser: roundTrip=" + ran
                    + " listenerScript=" + listenerScriptRan + " devTools="
                    + devTools + " usageStats=" + usageStats
                    + " violations=" + violations.size()
                    + " pageErrors=" + errors);
            violations.stream().distinct()
                    .forEach(v -> System.out.println("    " + firstLine(v)));
            System.out.println("  violation events (disposition | directive"
                    + " | blocked | source | sample):");
            ((List<?>) page.evaluate("() => window.cspViolations")).stream()
                    .distinct()
                    .forEach(e -> System.out.println("    " + e));
            assertTrue(ran, "round trip");
            assertEquals(true, listenerScriptRan, "inline listener script");
            if (!CASE.equals(Cases.CONFIGURER_WARN)
                    && !CASE.equals(Cases.CONFIGURER)) {
                assertEquals(List.of(), violations.stream()
                        .filter(v -> !isReportOnly(v)).toList(),
                        "nothing is blocked");
            }
            if (Cases.WARN_VAADIN_POLICY.contains(CASE)
                    || Cases.STRICT_DEV_VAADIN_POLICY.contains(CASE)
                    || CASE.equals(Cases.CONFIGURER_WARN_REPORT_ONLY)
                    || CASE.equals(Cases.CONFIGURER_REPORT_ONLY)) {
                // The report-only policy works in development mode: the
                // image from another origin is reported
                assertTrue(violations.stream()
                        .anyMatch(v -> v.contains("127.0.0.1")
                                && v.contains("img-src")),
                        "image reported: " + violations);
            }
        }
        if (CASE.equals(Cases.WARN_REPORT_URI)
                || CASE.equals(Cases.STRICT_REPORT_URI)) {
            String reports = fetch(Cases.REPORT_PATH).body();
            System.out.println("  reports at " + Cases.REPORT_PATH + ": "
                    + firstLine(reports));
            assertTrue(reports.contains("127.0.0.1"),
                    "the collector got the image report: " + reports);
        }
    }

    /**
     * With Vite, the page reloads when {@code vite-devmode.ts} fails to load,
     * for example after a server restart. Before vaadin/flow#27629 this was an
     * {@code onerror} attribute, which a strict policy blocks; now it is an
     * inline script with the nonce. The test makes the first request for the
     * file fail and counts how often the page loads.
     */
    @Test
    void viteEntryPointFailureReloads() throws Exception {
        assumeTrue(fetch("/").body().contains("@vite/client"),
                "only with Vite (vaadin.frontend.hotdeploy=true)");
        try (BrowserContext context = browser.newContext()) {
            Page page = context.newPage();
            List<String> violations = new ArrayList<>();
            page.onConsoleMessage(message -> {
                if (message.text().contains("Content Security Policy")) {
                    violations.add(firstLine(message.text()));
                }
            });
            int[] failed = { 0 };
            page.route("**/generated/vite-devmode.ts*", route -> {
                if (failed[0]++ == 0) {
                    route.abort();
                } else {
                    route.resume();
                }
            });
            // Counts the requests for the page itself: the reload can happen
            // before the first page fires its load event
            int[] loads = { 0 };
            page.onRequest(request -> {
                if (request.isNavigationRequest()
                        && request.frame() == page.mainFrame()) {
                    loads[0]++;
                }
            });
            page.navigate(BASE + "/");
            page.waitForTimeout(5000);
            Object entryPointLoaded = page.evaluate("""
                    () => performance.getEntriesByType('resource')
                        .some(e => new URL(e.name).pathname
                            === '/VAADIN/generated/vite-devmode.ts'
                            && e.responseStatus === 200)""");
            System.out.println("  vite-devmode.ts failed once: requests="
                    + failed[0] + " pageLoads=" + loads[0]
                    + " loadedAfterReload=" + entryPointLoaded
                    + " violations=" + violations);
            assertTrue(loads[0] >= 2, "the page reloads after the failure");
            assertEquals(true, entryPointLoaded,
                    "vite-devmode.ts loads after the reload");
        }
    }

    @Test
    void existingReportOnlyHeaderWarnedOnce() throws Exception {
        for (int i = 0; i < 3; i++) {
            fetch("/");
        }
        String body = fetch(Cases.WARNINGS_PATH).body();
        System.out.println("  warnings of IndexHtmlRequestHandler: " + body);
        // Since 07aa51f125, warn checks the header in development mode too,
        // and since 48a5f90fe3 strict does as well
        long count = body.split("Content-Security-Policy-Report-Only",
                -1).length - 1;
        boolean existing = CASE.equals(Cases.WARN_EXISTING_REPORT_ONLY)
                || CASE.equals(Cases.STRICT_EXISTING_REPORT_ONLY);
        assertEquals(existing ? 1 : 0, count,
                "warnings about an existing report-only header");
        if (existing) {
            // Since 1a614f06dd the warning names the mode
            String mode = CASE.startsWith("strict") ? "strict" : "warn";
            assertTrue(body.contains("=" + mode + "'"),
                    "the warning names the " + mode + " mode: " + body);
        }
    }

    private static String firstLine(String text) {
        String line = text.lines().findFirst().orElse("");
        return line.length() > 220 ? line.substring(0, 220) + "..." : line;
    }

    private static boolean isReportOnly(String violation) {
        return violation.startsWith("[Report Only]")
                || violation.contains("The policy is report-only");
    }

    private static boolean clickRoundTrip(Page page) {
        try {
            page.waitForSelector("#round-trip",
                    new Page.WaitForSelectorOptions().setTimeout(20000));
            page.click("#round-trip");
            page.waitForSelector("#round-trip-result:has-text('answered')",
                    new Page.WaitForSelectorOptions().setTimeout(10000)
                            .setState(WaitForSelectorState.VISIBLE));
            return true;
        } catch (com.microsoft.playwright.TimeoutError e) {
            return false;
        }
    }

    private static String meta(String body, String name) {
        Matcher matcher = Pattern.compile("<meta name=\"" + name
                + "\" content=\"([^\"]*)\"").matcher(body);
        assertTrue(matcher.find(), "no meta " + name);
        return org.jsoup.parser.Parser.unescapeEntities(matcher.group(1),
                true);
    }

    private static String nonceOf(String policy) {
        Matcher matcher = NONCE_SOURCE.matcher(policy);
        assertTrue(matcher.find(), "no nonce in " + policy);
        return matcher.group(1);
    }

    private static Set<String> scriptNonces(String body) {
        Set<String> nonces = new LinkedHashSet<>();
        Matcher scripts = SCRIPT_TAG.matcher(body);
        while (scripts.find()) {
            Matcher nonce = NONCE_ATTR.matcher(scripts.group());
            nonces.add(nonce.find() ? nonce.group(1) : "<none>");
        }
        return nonces;
    }

    private static HttpResponse<String> fetch(String path) throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(
                    HttpRequest.newBuilder(URI.create(BASE + path)).build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }
}
