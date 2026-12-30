package org.vaadin.example.tests;

import java.net.URLEncoder;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs all checks that apply to a case and collects the failures. */
class Checks {

    private static final int DOWNLOAD_SIZE = 5_000_000;
    private static final String PUSHED = "Pushed 1";

    @FunctionalInterface
    private interface Body {
        void run() throws Exception;
    }

    private final CaseSpec spec;
    private final AppProcess app;
    private final String root;
    private final String vaadin;
    private final Map<Check, String> failures = new EnumMap<>(Check.class);
    private int count;

    Checks(CaseSpec spec, AppProcess app) {
        this.app = app;
        this.spec = spec;
        root = app.baseUrl();
        vaadin = root + spec.prefix();
    }

    int count() {
        return count;
    }

    /** Returns the failed checks with their messages. */
    Map<Check, String> run() {
        check(Check.CONCURRENT_START, this::concurrentStart);
        dispatch();
        methods();
        responses();
        vaadin();
        security();
        springMvc();
        hilla();
        stop();
        return failures;
    }

    private void concurrentStart() throws Exception {
        List<CompletableFuture<HttpResponse<String>>> responses = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            responses.add(new Browser(vaadin).getAsync("/probe"));
        }
        for (CompletableFuture<HttpResponse<String>> future : responses) {
            HttpResponse<String> response = future.get(30, TimeUnit.SECONDS);
            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("pathInfo=/probe"),
                    response.body());
            assertSecurityHeaders("first request", response);
        }
    }

    private void dispatch() {
        Browser browser = new Browser(vaadin);
        // An app that replaces the controller with a forward keeps the forward
        String type = spec.get("app.controller").equals("FORWARD") ? "FORWARD"
                : "REQUEST";
        check(Check.DIRECT_CALL, () -> assertEquals(type,
                probe(browser.get("/probe"), "dispatcherType")));
        check(Check.PATHS, () -> {
            HttpResponse<String> response = browser
                    .get("/probe/a%20b%C3%BC/c?x=y");
            assertEquals(spec.prefix(), probe(response, "servletPath"));
            assertEquals("/probe/a b\u00fc/c", probe(response, "pathInfo"));
            assertEquals(spec.app().contextPath + spec.prefix()
                    + "/probe/a%20b%C3%BC/c", probe(response, "requestUri"));
        });
        check(Check.RIGHT_SERVLET, () -> {
            HttpResponse<String> response = browser.get("/probe");
            String name = spec.app().module.equals("custom")
                    ? "appVaadinServlet"
                    : "springServlet";
            assertEquals(spec.properties().getOrDefault("app.servlet-name",
                    name), probe(response, "servlet"));
            assertEquals(
                    spec.get("app.controller").equals("DECORATE") ? "true"
                            : "null",
                    probe(response, "decorated"), "controller decorated");
        });
        check(Check.ASYNC_SUPPORTED, () -> assertEquals(
                String.valueOf(spec.asyncExpected()),
                probe(browser.get("/probe"), "asyncSupported")));
    }

    private void methods() {
        Browser browser = new Browser(vaadin);
        check(Check.OPTIONS, () -> {
            HttpResponse<String> response = browser
                    .send(browser.request("/probe").method("OPTIONS",
                            BodyPublishers.noBody()));
            assertEquals("200 ",
                    response.statusCode() + " " + response.body());
            assertTrue(response.headers().firstValue("Allow").orElse("")
                    .contains("PUT"), "no Allow header");
            HttpResponse<String> view = browser.send(browser.request("/")
                    .method("OPTIONS", BodyPublishers.noBody()));
            assertEquals("200 ", view.statusCode() + " " + view.body());
            assertTrue(view.headers().allValues("Set-Cookie").isEmpty(),
                    "a session was created");
        }, spec.throughSpringMvc());
        check(Check.OTHER_METHODS, () -> {
            String token = Browser.find(
                    "name=\"_csrf\"[^>]*content=\"([^\"]+)\"",
                    browser.get("/").body());
            for (String method : List.of("PUT", "DELETE", "PATCH")) {
                assertEquals(method, probe(browser.send(browser
                        .request("/probe").header("X-CSRF-TOKEN", token)
                        .method(method, BodyPublishers.ofString("x"))),
                        "method"));
            }
        });
    }

    private void hilla() {
        boolean hilla = spec.app().module.equals("hilla");
        // The endpoints and the push of Hilla are not below the Vaadin mapping
        check(Check.HILLA_ENDPOINT, () -> {
            Browser browser = new Browser(root);
            String token = csrfToken(browser);
            assertEquals("200 \"Hello Hilla\"", call(browser, token,
                    "sayHello", "{\"name\":\"Hilla\"}"));
            String response = call(browser, "wrong", "sayHello",
                    "{\"name\":\"Hilla\"}");
            assertTrue(response.matches("(?s)40[13] .*"), response);
        }, hilla);
        check(Check.HILLA_ENDPOINT_LOGIN, () -> {
            Browser browser = new Browser(root);
            String response = call(browser, csrfToken(browser), "userName",
                    "{}");
            assertTrue(response.startsWith("401 "), response);
            browser.login(spec.prefix() + "/login", "user");
            assertEquals("200 \"user\"",
                    call(browser, csrfToken(browser), "userName", "{}"));
        }, hilla);
        check(Check.HILLA_PUSH, () -> {
            String messages = new Browser(root)
                    .subscribe("HelloService", "ticks", "complete")
                    .get(10, TimeUnit.SECONDS);
            for (int i = 1; i <= 3; i++) {
                assertTrue(messages.contains("Tick " + i), messages);
            }
        }, hilla);
        check(Check.HILLA_VIEW, () -> {
            Browser browser = new Browser(vaadin);
            HttpResponse<String> view = browser.get("/hilla");
            assertEquals(200, view.statusCode());
            assertTrue(view.body().contains("<div id=\"outlet\">"),
                    view.body());
            assertSecurityHeaders("React view", view);
            assertRedirect("/login", browser.get("/hilla-private"));
            assertRedirect("/hilla-private", browser.login("user"));
            assertEquals(200, browser.get("/hilla-private").statusCode());
        }, hilla);
    }

    private String csrfToken(Browser browser) throws Exception {
        return Browser.find("name=\"_csrf\"[^>]*content=\"([^\"]+)\"",
                browser.get(spec.prefix() + "/").body());
    }

    private static String call(Browser browser, String token, String method,
            String parameters) throws Exception {
        HttpResponse<String> response = browser.send(browser
                .request("/connect/HelloService/" + method)
                .setHeader("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header("X-CSRF-TOKEN", token)
                .POST(BodyPublishers.ofString(parameters)));
        return response.statusCode() + " " + response.body();
    }

    private void stop() {
        check(Check.STOP, () -> assertStops(app));
        check(Check.STOP_UNUSED, () -> {
            try (AppProcess unused = AppProcess.start(spec, "-unused")) {
                assertStops(unused);
            }
        }, spec.lazy());
    }

    private static void assertStops(AppProcess app) throws Exception {
        String log = app.stop();
        assertFalse(log.contains("Exception"), () -> log.lines()
                .filter(line -> line.contains("Exception")).findFirst()
                .orElseThrow());
    }

    private void responses() {
        Browser browser = new Browser(vaadin);
        check(Check.HEADERS, () -> {
            for (String path : List.of("/", "/login", "/public.txt",
                    "/?v-r=init&query=&location=", "/probe",
                    "/probe?do=stream", "/probe?do=error",
                    "/probe?do=redirect", "/probe?do=status",
                    "/VAADIN/build/missing.js")) {
                assertSecurityHeaders(path, browser.get(path));
            }
        });
        check(Check.HEAD, () -> {
            HttpResponse<String> response = browser
                    .send(browser.request("/").HEAD());
            assertEquals(200, response.statusCode());
            assertEquals("", response.body());
        });
        check(Check.ERROR_STATUS, () -> assertEquals(418,
                browser.get("/probe?do=error").statusCode()));
        check(Check.REDIRECT, () -> {
            HttpResponse<String> response = browser.get("/probe?do=redirect");
            assertEquals("302 " + spec.app().contextPath + "/redirect-target",
                    response.statusCode() + " " + location(response));
        });
        check(Check.EXCEPTION, () -> assertEquals(500,
                browser.get("/probe?do=throw").statusCode()));
        check(Check.FLUSH, () -> assertEquals("first second",
                browser.get("/probe?do=flush").body()));
        check(Check.NO_CONTENT, () -> assertEquals(204,
                browser.get("/probe?do=status").statusCode()));
        check(Check.WRAPPER_FILTER, () -> {
            HttpResponse<String> response = browser
                    .get("/probe/etag?do=stream");
            assertEquals("200 stream body",
                    response.statusCode() + " " + response.body());
            String etag = response.headers().firstValue("ETag").orElse("");
            assertFalse(etag.isEmpty(), "no ETag header");
            assertEquals(304,
                    browser.send(browser.request("/probe/etag?do=stream")
                            .header("If-None-Match", etag).GET())
                            .statusCode(),
                    "If-None-Match");
        });
    }

    private void vaadin() {
        Browser browser = new Browser(vaadin);
        check(Check.PUBLIC_VIEW, () -> {
            assertEquals(200, browser.get("/").statusCode());
            assertTrue(browser.open("").content.contains("public-view"),
                    "the response does not contain the public view");
        });
        check(Check.STATIC_FILE, () -> {
            if (spec.prefix().isEmpty()) {
                assertEquals("file served by Vaadin",
                        browser.get("/public.txt").body().strip());
            }
            String bundle = Browser.find("(VAADIN/build/[^\"]+\\.js)",
                    browser.get("/").body());
            HttpResponse<String> response = browser.get("/" + bundle);
            assertEquals(200, response.statusCode(), bundle);
            assertEquals(response.headers().firstValueAsLong("Content-Length")
                    .orElse(response.body().getBytes(
                            StandardCharsets.UTF_8).length),
                    response.body().getBytes(StandardCharsets.UTF_8).length);
            assertEquals(404,
                    browser.get("/VAADIN/build/missing.js").statusCode());
        });
        check(Check.DOWNLOAD, () -> {
            String content = browser.open("").content;
            String path = Browser.find(
                    "\"key\":\"href\"[^}]*?\"(VAADIN/dynamic/[^\"]+)\"",
                    content);
            HttpResponse<String> response = browser.get("/" + path);
            assertEquals(200, response.statusCode());
            assertEquals(DOWNLOAD_SIZE, response.body().length());
            assertEquals('a' + (DOWNLOAD_SIZE - 1) % 26,
                    response.body().charAt(DOWNLOAD_SIZE - 1));
        });
        check(Check.UPLOAD, () -> {
            Browser.Ui ui = browser.open("");
            assertEquals(200, browser.send(browser.request(uploadPath(ui))
                    .header("X-Filename", "raw.bin")
                    .header("Content-Type", "application/octet-stream")
                    .POST(BodyPublishers.ofByteArray(new byte[3_000_000])))
                    .statusCode());
            assertTrue(ui.click("start-push").contains(
                    "Uploaded raw.bin 3000000"), "not in the view");
        });
        // VaadinMVCWebAppInitializer has no multipart configuration
        check(Check.UPLOAD_MULTIPART, () -> {
            Browser.Ui ui = browser.open("");
            String body = """
                    --limit\r
                    Content-Disposition: form-data; name="file"; \
                    filename="part.txt"\r
                    Content-Type: text/plain\r
                    \r
                    multipart content\r
                    --limit--\r
                    """;
            assertEquals(200, browser.send(browser.request(uploadPath(ui))
                    .header("Content-Type",
                            "multipart/form-data; boundary=limit")
                    .POST(BodyPublishers.ofString(body))).statusCode());
            assertTrue(ui.click("start-push").contains(
                    "Uploaded part.txt 17"), "not in the view");
        }, !spec.app().module.equals("mvc"));
        check(Check.PUSH_LONG_POLLING, () -> {
            Browser.Ui ui = browser.open("");
            String poll = ui.connectLongPolling();
            for (int i = 1; i <= 3; i++) {
                CompletableFuture<HttpResponse<String>> response = browser
                        .getAsync(poll);
                Thread.sleep(300);
                ui.click("start-push");
                // Like the client: poll again when a response comes too early
                long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
                while (!response.get(10, TimeUnit.SECONDS).body()
                        .contains("Pushed " + i)) {
                    assertTrue(System.nanoTime() < end, "no push " + i);
                    response = browser.getAsync(poll);
                }
            }
        });
        check(Check.PUSH_WEBSOCKET, () -> {
            Browser.Ui ui = browser.open("");
            CompletableFuture<String> push = ui.connectWebSocket(PUSHED);
            ui.click("start-push");
            push.get(10, TimeUnit.SECONDS);
        });
    }

    private static String uploadPath(Browser.Ui ui) {
        return "/" + Browser.find("\"target\"[^}]*?\"(VAADIN/dynamic/[^\"]+)\"",
                ui.content);
    }

    private void security() {
        check(Check.PRIVATE_REDIRECT, () -> assertRedirect("/login",
                new Browser(vaadin).get("/private")));
        Browser user = new Browser(vaadin);
        check(Check.LOGIN, () -> {
            user.get("/private");
            assertRedirect("/private", user.login("user"));
            assertTrue(user.open("private").content.contains("User: user"),
                    "the response does not contain the private view");
            assertEquals("user", probe(user.get("/probe"), "user"));
        });
        check(Check.ADMIN_DENIED, () -> assertFalse(
                user.open("admin").content.contains("admin-view"),
                "the response contains the admin view"));
        check(Check.ADMIN_VIEW, () -> {
            Browser admin = new Browser(vaadin);
            admin.login("admin");
            assertTrue(admin.open("admin").content.contains("admin-view"),
                    "the response does not contain the admin view");
        });
    }

    private void springMvc() {
        Browser browser = new Browser(root);
        boolean custom = spec.app().module.equals("custom");
        boolean apiServlet = custom
                && !spec.get("app.layout").equals("DISPATCHER_ROOT");
        // VaadinMVCWebAppInitializer has no DispatcherServlet for /ui/*
        boolean mvcUi = spec.app().module.equals("mvc")
                && !spec.prefix().isEmpty();
        if (!mvcUi) {
            check(Check.CONTROLLER, () -> assertEquals(
                    "Hello from the REST API",
                    browser.get("/api/hello").body()));
            if (spec.asyncExpected()) {
                check(Check.CONTROLLER_ASYNC,
                        () -> assertEquals("Hello from async",
                                browser.get("/api/async").body()));
            }
            check(Check.CONTROLLER_FORWARD, () -> {
                HttpResponse<String> response = browser
                        .get("/api/forward?to=" + URLEncoder.encode(
                                spec.prefix() + "/probe/target",
                                StandardCharsets.UTF_8));
                assertEquals("/probe/target", probe(response, "pathInfo"));
                assertSecurityHeaders("forward", response);
            });
            check(Check.API_UNKNOWN, () -> {
                // Without a DispatcherServlet for /api/, Vaadin gets the path
                HttpResponse<String> response = browser
                        .get("/api/probe/unknown");
                assertEquals(404, response.statusCode());
                assertFalse(response.body().contains("pathInfo="),
                        "Vaadin handled the request");
            }, apiServlet || !spec.prefix().isEmpty());
        }
        if (!mvcUi && !apiServlet) {
            check(Check.RESOURCE_HANDLER,
                    () -> assertEquals("file served by Spring MVC",
                            browser.get("/files/spring.txt").body().strip()));
        }
        if (spec.throughSpringMvc()) {
            check(Check.EXCLUDED_URL, () -> assertEquals(404,
                    browser.get("/excluded/page").statusCode()));
        }
        if (spec.prefix().isEmpty()) {
            check(Check.ERROR_PAGE, () -> {
                HttpResponse<String> response = browser.get("/api/gone");
                assertEquals(410, response.statusCode());
                assertEquals("/probe/error-page",
                        probe(response, "pathInfo"));
            });
        }
        if (spec.has("app.second-servlet-root-flag")) {
            check(Check.SECOND_SERVLET, () -> assertEquals(
                    "secondVaadinServlet",
                    probe(browser.get("/second/probe"), "servlet")));
        }
    }

    private void check(Check check, Body body) {
        check(check, body, true);
    }

    private void check(Check check, Body body, boolean applies) {
        if (!applies) {
            return;
        }
        count++;
        try {
            body.run();
        } catch (Exception | AssertionError e) {
            failures.put(check, e instanceof AssertionError ? e.getMessage()
                    : e.toString());
        }
    }

    private static String probe(HttpResponse<String> response, String key) {
        return response.body().lines()
                .filter(line -> line.startsWith(key + "=")).findFirst()
                .map(line -> line.substring(key.length() + 1))
                .orElseThrow(() -> new AssertionError(
                        "Vaadin did not handle the request, status "
                                + response.statusCode()));
    }

    private static void assertSecurityHeaders(String what,
            HttpResponse<String> response) {
        for (String header : List.of("X-Content-Type-Options",
                "X-Frame-Options")) {
            assertEquals(1, response.headers().allValues(header).size(),
                    header + " of " + what + " (" + response.statusCode()
                            + ")");
        }
    }

    private static String location(HttpResponse<String> response) {
        // Spring Security adds "?continue" when it goes back to a saved request
        return response.headers().firstValue("Location").orElse("")
                .replaceFirst("\\?continue$", "")
                .replaceFirst("^http://localhost:\\d+", "");
    }

    private void assertRedirect(String path, HttpResponse<String> response) {
        assertEquals(
                "302 " + spec.app().contextPath + spec.prefix() + path,
                response.statusCode() + " " + location(response));
    }
}
