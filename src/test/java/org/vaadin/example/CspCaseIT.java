package org.vaadin.example;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.vaadin.example.ExistingHeaderFilter;
import org.vaadin.example.security.Cases;
import org.vaadin.example.security.ConfigurerCustomSecurity;
import org.vaadin.example.security.HeadersFrameAncestorsSecurity;
import org.vaadin.example.security.HeadersLegacySecurity;
import org.vaadin.example.security.HeadersNonceSecurity;
import org.vaadin.example.security.TwoChainsSecurity;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitForSelectorState;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks one case, the one the application was started with
 * ({@code -Dcsp.case=<name>}), in production mode. See README.md for the
 * expected results and how to run all cases.
 */
public class CspCaseIT {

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

    private static Playwright playwright;
    private static Browser browser;

    @BeforeAll
    static void startBrowser() {
        playwright = Playwright.create();
        browser = playwright.chromium()
                .launch(new BrowserType.LaunchOptions().setHeadless(true));
        System.out.println("=== CSP case: " + CASE);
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

    // ---------------------------------------------------------------- headers

    @Test
    void bootstrapPage_headers() throws Exception {
        HttpResponse<String> response = fetch("/");
        assertEquals(200, response.statusCode());
        List<String> enforced = response.headers().allValues(CSP);
        List<String> reportOnly = response.headers().allValues(CSP_REPORT_ONLY);
        Set<String> scriptNonces = scriptNonces(response.body());
        System.out.println("  / enforced=" + enforced + " reportOnly="
                + reportOnly + " scriptNonces=" + scriptNonces);

        switch (CASE) {
        case Cases.VAADIN_ONLY, Cases.TWO_CHAINS, Cases.CONFIGURER,
                Cases.CONFIGURER_MATCHER, Cases.CONFIGURER_AND_HEADERS,
                Cases.CONFIGURER_HEADERS_DISABLED, Cases.CONFIGURER_CUSTOM,
                Cases.HEADERS_NONCE, Cases.CONFIGURER_WARN,
                Cases.CONFIGURER_OFF -> {
            // warn/off: since 2d7db03818 the provided nonce is put on the
            // scripts in every mode
            assertEquals(1, enforced.size(), "one enforced policy");
            assertEquals(List.of(), reportOnly);
            assertNonceMatches(enforced.get(0), scriptNonces);
            String policy = enforced.get(0);
            if (CASE.equals(Cases.HEADERS_NONCE)) {
                assertEquals(HeadersNonceSecurity.POLICY.replace("{nonce}",
                        nonceOf(policy)), policy);
            } else {
                assertTrue(policy.startsWith("default-src 'self'; script-src"),
                        "the strict policy of Vaadin: " + policy);
            }
            if (CASE.equals(Cases.CONFIGURER_CUSTOM)) {
                assertTrue(policy.contains("img-src 'self' data: "
                        + ConfigurerCustomSecurity.EXTRA_IMG_SRC), policy);
                assertTrue(policy.contains("form-action 'self'"), policy);
            }
            if (CASE.equals(Cases.CONFIGURER_AND_HEADERS)) {
                assertFalse(policy.contains("sandbox"),
                        "the configurer replaces http.headers(): " + policy);
            }
        }
        case Cases.CONFIGURER_REPORT_ONLY, Cases.CONFIGURER_WARN_REPORT_ONLY -> {
            assertEquals(List.of(), enforced,
                    "no enforced policy, Vaadin does not send its own");
            assertEquals(1, reportOnly.size());
            assertNonceMatches(reportOnly.get(0), scriptNonces);
            assertTrue(reportOnly.get(0)
                    .startsWith("default-src 'self'; script-src"),
                    "the strict policy of Vaadin: " + reportOnly.get(0));
        }
        // vaadin/flow#27612: the warn mode sends the strict policy of Vaadin
        // as report-only
        case Cases.WARN_VAADIN_ONLY, Cases.WARN_REPORT_URI -> {
            assertEquals(List.of(), enforced, "nothing enforced in warn");
            assertEquals(1, reportOnly.size(), "one report-only policy");
            assertNonceMatches(reportOnly.get(0), scriptNonces);
            assertTrue(reportOnly.get(0)
                    .startsWith("default-src 'self'; script-src"),
                    "the strict policy of Vaadin: " + reportOnly.get(0));
            assertEquals(CASE.equals(Cases.WARN_REPORT_URI),
                    reportOnly.get(0)
                            .contains("report-uri " + Cases.REPORT_PATH),
                    "report-uri added by the listener: " + reportOnly.get(0));
        }
        case Cases.WARN_EXISTING_ENFORCED -> {
            assertEquals(List.of(ExistingHeaderFilter.ENFORCED_POLICY),
                    enforced, "the enforced policy of the app is left alone");
            assertEquals(1, reportOnly.size(), "one report-only policy");
            assertNonceMatches(reportOnly.get(0), scriptNonces);
            assertTrue(reportOnly.get(0)
                    .startsWith("default-src 'self'; script-src"),
                    "the strict policy of Vaadin: " + reportOnly.get(0));
        }
        case Cases.WARN_EXISTING_REPORT_ONLY -> {
            assertEquals(List.of(), enforced);
            assertEquals(List.of(ExistingHeaderFilter.REPORT_ONLY_POLICY),
                    reportOnly,
                    "the report-only policy of the app is kept, Vaadin "
                            + "does not send its own");
            // No policy of Vaadin is sent, so no nonce on the scripts
            assertEquals(Set.of("<none>"), scriptNonces);
        }
        case Cases.OFF_VAADIN_ONLY -> {
            assertEquals(List.of(), enforced);
            assertEquals(List.of(), reportOnly);
            assertEquals(Set.of("<none>"), scriptNonces,
                    "no nonce in the off mode");
        }
        case Cases.HEADERS_LEGACY -> {
            assertEquals(List.of(HeadersLegacySecurity.POLICY), enforced);
            assertEquals(1, scriptNonces.size(),
                    "the scripts have the nonce of Spring Security, which "
                            + "the policy does not mention");
        }
        case Cases.HEADERS_FRAME_ANCESTORS -> {
            assertEquals(List.of(HeadersFrameAncestorsSecurity.POLICY),
                    enforced,
                    "no policy that restricts scripts in the strict mode");
            assertEquals(1, scriptNonces.size());
        }
        default -> throw new IllegalStateException("Unknown case " + CASE);
        }
    }

    @Test
    void noPolicyPath_headers() throws Exception {
        HttpResponse<String> response = fetch("/" + Cases.NO_POLICY_PATH);
        assertEquals(200, response.statusCode());
        List<String> enforced = response.headers().allValues(CSP);
        Set<String> scriptNonces = scriptNonces(response.body());
        System.out.println("  /" + Cases.NO_POLICY_PATH + " enforced="
                + enforced + " scriptNonces=" + scriptNonces);
        if (CASE.equals(Cases.CONFIGURER_MATCHER)) {
            // What the PR pins: nonce of Spring Security, no policy at all
            assertEquals(List.of(), enforced,
                    "Spring Security decides where its policy applies");
            assertEquals(1, scriptNonces.size(),
                    "the scripts have the (unused) nonce of Spring Security");
        }
    }

    @Test
    void api_headers() throws Exception {
        HttpResponse<String> response = fetch("/api/hello");
        List<String> enforced = response.headers().allValues(CSP);
        System.out.println("  /api/hello status=" + response.statusCode()
                + " enforced=" + enforced);
        if (CASE.equals(Cases.TWO_CHAINS)) {
            assertEquals(200, response.statusCode());
            assertEquals(List.of(TwoChainsSecurity.API_POLICY), enforced);
        }
    }

    @Test
    void defaultSecurityHeaders() throws Exception {
        HttpResponse<String> response = fetch("/");
        Optional<String> frameOptions = response.headers()
                .firstValue("X-Frame-Options");
        Optional<String> contentTypeOptions = response.headers()
                .firstValue("X-Content-Type-Options");
        System.out.println("  / X-Frame-Options=" + frameOptions
                + " X-Content-Type-Options=" + contentTypeOptions);
        if (CASE.equals(Cases.CONFIGURER_HEADERS_DISABLED)) {
            // Vaadin itself sends X-Frame-Options: SAMEORIGIN when the
            // response has none (vaadin/flow#24525); Spring Security's
            // default is DENY
            assertEquals(Optional.of("SAMEORIGIN"), frameOptions,
                    "http.headers().disable() should keep the default "
                            + "headers of Spring Security off");
            assertEquals(Optional.empty(), contentTypeOptions);
            assertEquals(Optional.empty(),
                    response.headers().firstValue("X-XSS-Protection"));
        } else {
            assertTrue(frameOptions.isPresent());
        }
    }

    // ---------------------------------------------------------------- browser

    @Test
    void bootstrapPage_runsInBrowser() {
        // warn/off run too since 2d7db03818 (provided nonce in every mode)
        boolean expectedToRun = true;
        // headers-legacy: default-src 'self' allows the script files of the
        // bundle, so the application starts, but every inline script (and
        // inline style) is blocked, also the one of PageInfoListener
        boolean expectedInlineScriptToRun = expectedToRun
                && !CASE.equals(Cases.HEADERS_LEGACY);
        for (String path : List.of("/", "/" + Cases.NO_POLICY_PATH)) {
            try (BrowserContext context = browser.newContext()) {
                Page page = context.newPage();
                List<String> violations = collectViolations(page);
                page.navigate(BASE + path);
                boolean ran = clickRoundTrip(page);
                Object listenerScriptRan = page
                        .evaluate("() => window.listenerScriptRan === true");
                System.out.println("  " + path + " in browser: roundTrip="
                        + ran + " listenerScript=" + listenerScriptRan
                        + " violations=" + violations.size());
                violations.stream().limit(5)
                        .forEach(v -> System.out.println("    " + v));
                assertEquals(expectedToRun, ran,
                        "round trip on " + path + ", violations: "
                                + violations);
                assertEquals(expectedInlineScriptToRun, listenerScriptRan,
                        "inline script of the listener on " + path);
                if (expectedInlineScriptToRun
                        && !CASE.equals(Cases.WARN_EXISTING_REPORT_ONLY)) {
                    // warn-existing-report-only: reported, not blocked
                    assertEquals(List.of(), violations.stream()
                            .filter(v -> v.contains("script")).toList(),
                            "script violations on " + path);
                }
            }
        }
    }

    @Test
    void crossOriginImage() {
        try (BrowserContext context = browser.newContext()) {
            Page page = context.newPage();
            page.navigate(BASE + "/");
            if (!clickRoundTrip(page)) {
                return; // the page does not run in this case
            }
            page.waitForTimeout(1000);
            Object width = page.evaluate(
                    "() => document.getElementById('cross-origin-image').naturalWidth");
            boolean loaded = ((Number) width).intValue() > 0;
            System.out.println("  image from 127.0.0.1 loaded=" + loaded);
            boolean expected = switch (CASE) {
            // No img-src restriction (or none enforced)
            case Cases.CONFIGURER_CUSTOM, Cases.CONFIGURER_REPORT_ONLY,
                    Cases.HEADERS_FRAME_ANCESTORS, Cases.HEADERS_NONCE,
                    Cases.WARN_VAADIN_ONLY, Cases.WARN_REPORT_URI,
                    Cases.WARN_EXISTING_REPORT_ONLY,
                    Cases.WARN_EXISTING_ENFORCED, Cases.OFF_VAADIN_ONLY,
                    Cases.CONFIGURER_WARN_REPORT_ONLY -> true;
            default -> false;
            };
            assertEquals(expected, loaded);
        }
    }

    @Test
    void executeJsString() {
        try (BrowserContext context = browser.newContext()) {
            Page page = context.newPage();
            List<String> violations = collectViolations(page);
            page.navigate(BASE + "/");
            if (!clickRoundTrip(page)) {
                return; // the page does not run in this case
            }
            List<String> console = new ArrayList<>();
            page.onConsoleMessage(m -> console
                    .add(m.type() + ": " + m.text().lines().findFirst().orElse("")));
            page.onPageError(e -> console.add("pageerror: " + e));
            page.click("#string-js");
            page.waitForTimeout(1500);
            console.forEach(m -> System.out.println("    console " + m));
            Object ran = page.evaluate(
                    "() => document.body.dataset.stringJs === 'ran'");
            String serverResult = page.textContent("#string-js-result");
            System.out.println("  executeJs(String) ran=" + ran + " server="
                    + serverResult + " violations=" + violations.size());
            violations.stream().limit(3)
                    .forEach(v -> System.out.println("    " + v));
            if (List.of(Cases.CONFIGURER_WARN, Cases.CONFIGURER_OFF)
                    .contains(CASE)) {
                // As the PR says: the configurer policy blocks it here
                assertEquals(false, ran);
            }
            if (Cases.REPORT_ONLY_CASES.contains(CASE)) {
                // vaadin/flow#27612: warn and off send it, and a report-only
                // policy does not block it
                assertTrue(serverResult.startsWith("sent"), serverResult);
                assertEquals(true, ran, "executeJs(String) ran");
                if (!CASE.equals(Cases.OFF_VAADIN_ONLY)) {
                    // The report-only policy (of Vaadin, of Spring Security
                    // or of the app filter) has no 'unsafe-eval': reported
                    assertTrue(violations.stream()
                            .anyMatch(v -> isReportOnly(v)
                                    && v.contains("unsafe-eval")),
                            "eval reported: " + violations);
                }
            }
        }
    }

    @Test
    void login_thenPrivateView() {
        try (BrowserContext context = browser.newContext()) {
            Page page = context.newPage();
            List<String> violations = collectViolations(page);
            page.navigate(BASE + "/private");
            page.waitForURL("**/login");
            page.locator("vaadin-login-form input[name=username]")
                    .fill("user");
            page.locator("vaadin-login-form input[name=password]")
                    .fill("user");
            page.locator("vaadin-login-form vaadin-button[slot=submit]")
                    .click();
            page.waitForSelector("#private-title",
                    new Page.WaitForSelectorOptions().setTimeout(15000));
            System.out.println("  login flow ok, violations="
                    + violations.size());
            if (!CASE.equals(Cases.HEADERS_LEGACY)
                    && !CASE.equals(Cases.WARN_EXISTING_REPORT_ONLY)) {
                assertEquals(List.of(), violations.stream()
                        .filter(v -> v.contains("script")).toList());
            }
        }
    }

    // ------------------------------------------- report-only (flow#27612)

    @Test
    void reportOnly_listenerSeesPolicy() throws Exception {
        if (!Cases.REPORT_ONLY_CASES.contains(CASE)) {
            return;
        }
        HttpResponse<String> response = fetch("/");
        String nonceMeta = meta(response.body(), "csp-nonce-of-vaadin");
        String policyMeta = meta(response.body(), "csp-policy-of-vaadin");
        System.out.println("  listener: nonce=" + nonceMeta + " policy="
                + policyMeta);
        switch (CASE) {
        case Cases.OFF_VAADIN_ONLY -> {
            assertEquals("null", nonceMeta);
            assertEquals("null", policyMeta);
        }
        case Cases.CONFIGURER_WARN_REPORT_ONLY -> {
            // Provided nonce: Vaadin has no policy of its own
            assertEquals("null", policyMeta);
            assertEquals(Set.of(nonceMeta), scriptNonces(response.body()));
        }
        default -> {
            // The warn mode now gives the listener the nonce and the policy
            assertNotEquals("null", nonceMeta);
            assertNotEquals("null", policyMeta);
            if (CASE.equals(Cases.WARN_EXISTING_REPORT_ONLY)) {
                // Finding 6: the listener gets a nonce and a policy, but
                // the policy is not sent and the nonce is not put on the
                // scripts (the header check runs after the listeners)
                assertEquals(Set.of("<none>"),
                        scriptNonces(response.body()));
            } else {
                assertEquals(Set.of(nonceMeta),
                        scriptNonces(response.body()));
            }
            if (Cases.WARN_VAADIN_POLICY.contains(CASE)) {
                assertEquals(List.of(policyMeta), response.headers()
                        .allValues(CSP_REPORT_ONLY),
                        "the header is the policy the listener saw");
            }
        }
        }
    }

    @Test
    void reportOnly_browserReportsWithoutBlocking() throws Exception {
        if (!Cases.REPORT_ONLY_CASES.contains(CASE)) {
            return;
        }
        try (BrowserContext context = browser.newContext()) {
            Page page = context.newPage();
            List<String> violations = collectViolations(page);
            page.navigate(BASE + "/");
            assertTrue(clickRoundTrip(page), "the application runs");
            page.waitForTimeout(1500);
            System.out.println("  violations=" + violations.size());
            violations.stream().limit(5)
                    .forEach(v -> System.out.println("    " + v));
            assertEquals(List.of(), violations.stream()
                    .filter(v -> !isReportOnly(v)).toList(),
                    "nothing is blocked");
            if (CASE.equals(Cases.OFF_VAADIN_ONLY)) {
                assertEquals(List.of(), violations);
            } else if (CASE.equals(Cases.WARN_EXISTING_REPORT_ONLY)) {
                // default-src 'self' of the app: inline scripts reported
                assertTrue(violations.stream()
                        .anyMatch(v -> v.contains("inline script")),
                        "inline scripts reported: " + violations);
            } else {
                // The image from 127.0.0.1 is outside img-src
                assertTrue(violations.stream()
                        .anyMatch(v -> v.contains("127.0.0.1")
                                && v.contains("img-src")),
                        "image reported: " + violations);
                assertEquals(List.of(), violations.stream()
                        .filter(v -> v.contains("script")).toList(),
                        "the policy allows the scripts of Vaadin");
            }
        }
        if (CASE.equals(Cases.WARN_REPORT_URI)) {
            HttpResponse<String> reports = fetch(Cases.REPORT_PATH);
            System.out.println("  reports at " + Cases.REPORT_PATH + ": "
                    + reports.body());
            assertEquals(200, reports.statusCode());
            assertTrue(reports.body().contains("127.0.0.1"),
                    "the collector got the image report: " + reports.body());
        }
    }

    @Test
    void reportOnly_existingHeaderWarnedOnce() throws Exception {
        if (!Cases.REPORT_ONLY_CASES.contains(CASE)) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            assertEquals(200, fetch("/").statusCode());
        }
        HttpResponse<String> response = fetch(Cases.WARNINGS_PATH);
        assertEquals(200, response.statusCode());
        String body = response.body();
        System.out.println("  warnings of IndexHtmlRequestHandler: " + body);
        long count = countOf(body, "Content-Security-Policy-Report-Only");
        assertEquals(CASE.equals(Cases.WARN_EXISTING_REPORT_ONLY) ? 1 : 0,
                count, "warnings about an existing report-only header");
    }

    // ---------------------------------------------------------------- helpers

    private static boolean clickRoundTrip(Page page) {
        try {
            page.waitForSelector("#round-trip",
                    new Page.WaitForSelectorOptions().setTimeout(10000));
            page.click("#round-trip");
            page.waitForSelector("#round-trip-result:has-text('answered')",
                    new Page.WaitForSelectorOptions().setTimeout(10000)
                            .setState(WaitForSelectorState.VISIBLE));
            return true;
        } catch (com.microsoft.playwright.TimeoutError e) {
            return false;
        }
    }

    private static List<String> collectViolations(Page page) {
        List<String> violations = new ArrayList<>();
        page.onConsoleMessage(message -> {
            if (message.text().contains("Content Security Policy")) {
                violations.add(message.text());
            }
        });
        return violations;
    }

    private static void assertNonceMatches(String policy,
            Set<String> scriptNonces) {
        String nonce = nonceOf(policy);
        assertEquals(Set.of(nonce), scriptNonces,
                "every script has the nonce of the policy " + policy);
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

    private static String meta(String body, String name) {
        Matcher matcher = Pattern.compile("<meta name=\"" + name
                + "\" content=\"([^\"]*)\"").matcher(body);
        assertTrue(matcher.find(), "no meta " + name);
        return org.jsoup.parser.Parser.unescapeEntities(matcher.group(1),
                true);
    }

    // Older Chromium starts the message with "[Report Only]", newer adds
    // "The policy is report-only, so the violation has been logged ..."
    private static boolean isReportOnly(String violation) {
        return violation.startsWith("[Report Only]")
                || violation.contains("The policy is report-only");
    }

    private static long countOf(String text, String part) {
        long count = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part,
                i + part.length())) {
            count++;
        }
        return count;
    }

    private static HttpResponse<String> fetch(String path) throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(
                    HttpRequest.newBuilder(URI.create(BASE + path)).build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }
}
