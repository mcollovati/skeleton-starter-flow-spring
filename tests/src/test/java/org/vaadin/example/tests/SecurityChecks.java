package org.vaadin.example.tests;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs all checks of a case and collects the failures. */
class SecurityChecks {

    static final String WARNING_TEXT = "was used before the Vaadin servlet was registered";

    private static final Pattern SECURITY_KEY = Pattern
            .compile("\"Vaadin-Security-Key\":\"([^\"]+)\"");
    private static final Pattern UI_ID = Pattern.compile("\"v-uiId\":(\\d+)");

    @FunctionalInterface
    private interface Body {
        void run() throws Exception;
    }

    private final CaseSpec spec;
    private final AppProcess app;
    private final Map<Check, String> failures = new EnumMap<>(Check.class);
    private int count;

    SecurityChecks(CaseSpec spec, AppProcess app) {
        this.spec = spec;
        this.app = app;
    }

    /** Returns the failed checks with their messages. */
    Map<Check, String> run() {
        Browser anonymous = new Browser();
        // First, because it also starts a servlet that is loaded lazily
        check(Check.LOGIN_VIEW, () -> assertEquals(200,
                anonymous.get(spec.prefix() + "/login").statusCode()));
        check(Check.PUBLIC_VIEW, () -> assertEquals(200,
                anonymous.get(spec.prefix() + "/").statusCode()));
        check(Check.PUBLIC_INIT, () -> assertTrue(
                anonymous.openView("").contains("public-view"),
                "the response does not contain the public view"));
        check(Check.PRIVATE_REDIRECT,
                () -> assertRedirect(spec.prefix() + "/login",
                        new Browser().get(spec.prefix() + "/private")));
        check(Check.STATIC_FILE, () -> assertEquals(200,
                anonymous.get(spec.prefix() + "/sw.js").statusCode()));
        check(Check.PWA_ICON, () -> assertEquals(200, anonymous
                .get(spec.prefix() + "/img/app-192x192.png").statusCode()));
        check(Check.PWA_MANIFEST, () -> assertEquals(200, anonymous
                .get(spec.prefix() + "/app.webmanifest").statusCode()));
        if (!spec.prefix().isEmpty()) {
            check(Check.OUTSIDE, () -> assertTrue(
                    new Browser().get("/private").statusCode() != 200,
                    "GET /private gives 200"));
        }

        Browser user = new Browser();
        check(Check.LOGIN, () -> {
            user.get(spec.prefix() + "/private");
            assertRedirect(spec.prefix() + "/private", user.login("user"));
        });
        check(Check.LOGIN_DEFAULT_TARGET,
                () -> assertRedirect(spec.prefix() + "/",
                        new Browser().login("user")));
        check(Check.PRIVATE_VIEW,
                () -> assertTrue(user.openView("private").contains("User: user"),
                        "the response does not contain the private view"));
        check(Check.ADMIN_DENIED, () -> {
            String response = user.openView("admin");
            assertFalse(response.contains("admin-view"),
                    "the response contains the admin view");
            assertTrue(response.contains("Could not navigate to"),
                    "the response does not contain the navigation error");
        });
        Browser admin = new Browser();
        check(Check.ADMIN_VIEW, () -> {
            admin.login("admin");
            assertTrue(admin.openView("admin").contains("admin-view"),
                    "the response does not contain the admin view");
        });
        if (spec.app() == CaseSpec.App.CUSTOM) {
            check(Check.REST_API, () -> {
                assertEquals(302,
                        new Browser().get("/api/hello").statusCode());
                assertEquals("Hello from the REST API",
                        user.get("/api/hello").body());
            });
        }
        check(Check.WARNING,
                () -> assertEquals(spec.warningExpected(),
                        app.log().contains(WARNING_TEXT),
                        "warning in the log"));
        return failures;
    }

    int count() {
        return count;
    }

    private void check(Check check, Body body) {
        count++;
        try {
            body.run();
        } catch (Exception | AssertionError e) {
            failures.put(check, String.valueOf(e.getMessage()));
        }
    }

    private void assertRedirect(String path, HttpResponse<String> response) {
        String location = response.headers().firstValue("Location").orElse("");
        // Spring Security adds "?continue" when it goes back to a saved request
        String target = location.replaceFirst("\\?continue$", "")
                .replaceFirst("^http://localhost:\\d+", "");
        assertEquals("302 " + spec.app().contextPath + path,
                response.statusCode() + " " + target);
    }

    /** A client with its own session. It does not follow redirects. */
    private class Browser {

        private final HttpClient client = HttpClient.newBuilder()
                .cookieHandler(new CookieManager()).build();

        HttpResponse<String> get(String path)
                throws IOException, InterruptedException {
            return send(request(path).GET());
        }

        /**
         * Sends the two requests that the browser sends after it has loaded
         * the page: the init request, and the UIDL request that navigates to
         * the route. Returns the UIDL response, with the content of the view.
         */
        String openView(String route) throws IOException, InterruptedException {
            HttpResponse<String> init = get(spec.prefix()
                    + "/?v-r=init&query=&location=" + route);
            assertEquals(200, init.statusCode(), "init request");
            String navigate = """
                    {"csrfToken":"%s","rpc":[{"type":"event","node":1,\
                    "event":"ui-navigate","data":{"route":"%s","query":"",\
                    "appShellTitle":"","historyState":null,"trigger":""}}],\
                    "syncId":0,"clientId":0}"""
                    .formatted(find(SECURITY_KEY, init.body()), route);
            HttpResponse<String> uidl = send(request(spec.prefix()
                    + "/?v-r=uidl&v-uiId=" + find(UI_ID, init.body()))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(navigate)));
            assertEquals(200, uidl.statusCode(), "UIDL request");
            return uidl.body();
        }

        private String find(Pattern pattern, String body) {
            Matcher matcher = pattern.matcher(body);
            assertTrue(matcher.find(), pattern + " is not in the response");
            return matcher.group(1);
        }

        /** Submits the login form of the login view. */
        HttpResponse<String> login(String user)
                throws IOException, InterruptedException {
            String form = "username=" + encode(user) + "&password="
                    + encode(user);
            return send(request(spec.prefix() + "/login")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form)));
        }

        private HttpRequest.Builder request(String path) {
            return HttpRequest.newBuilder(URI.create(app.baseUrl() + path))
                    .header("Accept", "text/html");
        }

        private HttpResponse<String> send(HttpRequest.Builder request)
                throws IOException, InterruptedException {
            return client.send(request.build(),
                    HttpResponse.BodyHandlers.ofString());
        }

        private String encode(String value) {
            return URLEncoder.encode(value, StandardCharsets.UTF_8);
        }
    }
}
