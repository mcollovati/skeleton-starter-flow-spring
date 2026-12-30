package org.vaadin.example.tests;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.vaadin.example.tests.CaseSpec.App;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * All cases. Each one starts an app and runs every {@link Check}. The results
 * are also written to {@code tests/target/results.md}.
 * <p>
 * Run some cases only: {@code -Dcases=boot-own,custom}. Each value is the start
 * of a case id.
 */
class UrlMappingIT {

    private static final Path RESULTS = Path.of("target", "results.md");
    private static final Map<String, String> ROWS = new ConcurrentHashMap<>();

    private static final String UI = "app.servlet-mapping=/ui/*";
    private static final String REGISTER_FIRST = "app.order=REGISTER_FIRST";

    static Stream<CaseSpec> bootCases() {
        return Stream.of(App.BOOT, App.BOOT_WAR)
                .flatMap(app -> bootCases(app,
                        app == App.BOOT ? "boot-" : "bootwar-"));
    }

    private static Stream<CaseSpec> bootCases(App app, String id) {
        return Stream.of(
                // Vaadin registers the servlet: nothing may change
                CaseSpec.of(id + "vaadin-root", app, ""),
                CaseSpec.of(id + "vaadin-ui", app, "/ui",
                        "vaadin.url-mapping=/ui/*"),
                // The app registers the servlet
                CaseSpec.of(id + "own-unset", app, "/ui", UI),
                CaseSpec.of(id + "own-same", app, "/ui", UI,
                        "vaadin.url-mapping=/ui/*"),
                CaseSpec.of(id + "own-different", app, "/ui", UI,
                        "vaadin.url-mapping=/other/*"),
                CaseSpec.of(id + "own-root", app, "",
                        "app.servlet-mapping=/*",
                        "vaadin.url-mapping=/other/*"),
                CaseSpec.of(id + "own-lazy", app, "/ui", UI,
                        "app.load-on-startup=-1"),
                CaseSpec.of(id + "own-path-rules", app, "/ui", UI,
                        "app.path-rules-prefix=/ui"),
                CaseSpec.of(id + "own-early-filter", app, "/ui", UI,
                        "app.early-filter=true")
                        .limitation(),
                CaseSpec.of(id + "own-early-filter-same", app, "/ui", UI,
                        "app.early-filter=true", "vaadin.url-mapping=/ui/*"),
                // Several mappings of one servlet
                CaseSpec.of(id + "own-vaadin-folder", app, "/ui",
                        "app.servlet-mapping=/ui/*,/VAADIN/*"),
                CaseSpec.of(id + "own-two-mappings", app, "/ui",
                        "app.servlet-mapping=/ui/*,/app2/*",
                        "vaadin.url-mapping=/ui/*"),
                CaseSpec.of(id + "own-exact-mapping", app, "/ui",
                        "app.servlet-mapping=/ui/*,/ui",
                        "vaadin.url-mapping=/ui/*"),
                // Not set: the first mapping in alphabetical order is used
                CaseSpec.of(id + "own-two-mappings-unset", app, "/app2",
                        "app.servlet-mapping=/ui/*,/app2/*"),
                // The property in another form than the servlet mapping
                CaseSpec.of(id + "vaadin-root-slash", app, "",
                        "vaadin.url-mapping=/"),
                CaseSpec.of(id + "own-slash", app, "/ui", UI,
                        "vaadin.url-mapping=/ui/"),
                // Two servlets, and the property matches none of them
                CaseSpec.of(id + "own-second-unset", app, "/ui", UI,
                        "app.second-mapping=/second/*").limitation(),
                // Vaadin's servlet and one more
                CaseSpec.of(id + "second-last", app, "/ui",
                        "vaadin.url-mapping=/ui/*",
                        "app.second-mapping=/second/*"),
                CaseSpec.of(id + "second-first", app, "/ui",
                        "vaadin.url-mapping=/ui/*",
                        "app.second-mapping=/second/*",
                        "app.second-load-on-startup=0"));
    }

    static Stream<CaseSpec> mvcCases() {
        return Stream.of(CaseSpec.of("mvc-root", App.MVC, ""),
                CaseSpec.of("mvc-ui", App.MVC, "/ui",
                        "vaadin.urlMapping=/ui/*"),
                CaseSpec.of("mvc-ui-path-rules", App.MVC, "/ui",
                        "vaadin.urlMapping=/ui/*",
                        "app.path-rules-prefix=/ui"),
                CaseSpec.of("mvc-ui-lazy", App.MVC, "/ui",
                        "vaadin.urlMapping=/ui/*",
                        "vaadin.load-on-startup=false"),
                CaseSpec.of("mvc-root-extra-mapping", App.MVC, "",
                        "app.extra-mapping=/extra/*"));
    }

    static Stream<CaseSpec> customCases() {
        return Stream.of(
                // The servlet is registered before the context is refreshed
                CaseSpec.of("custom-register-first-unset", App.CUSTOM, "/ui",
                        UI, REGISTER_FIRST),
                CaseSpec.of("custom-register-first-different", App.CUSTOM,
                        "/ui", UI, REGISTER_FIRST,
                        "vaadin.urlMapping=/other/*"),
                CaseSpec.of("custom-register-first-root", App.CUSTOM, "",
                        "app.servlet-mapping=/*", REGISTER_FIRST,
                        "vaadin.urlMapping=/other/*"),
                CaseSpec.of("custom-register-first-lazy", App.CUSTOM, "/ui", UI,
                        REGISTER_FIRST, "app.load-on-startup=-1"),
                CaseSpec.of("custom-register-first-path-rules", App.CUSTOM,
                        "/ui", UI, REGISTER_FIRST, "app.path-rules-prefix=/ui"),
                CaseSpec.of("custom-register-first-vaadin-folder", App.CUSTOM,
                        "/ui", "app.servlet-mapping=/ui/*,/VAADIN/*",
                        REGISTER_FIRST),
                CaseSpec.of("custom-register-first-two-mappings", App.CUSTOM,
                        "/ui", "app.servlet-mapping=/ui/*,/app2/*",
                        REGISTER_FIRST, "vaadin.urlMapping=/ui/*"),
                CaseSpec.of("custom-register-first-second-first", App.CUSTOM,
                        "/ui", UI, REGISTER_FIRST, "vaadin.urlMapping=/ui/*",
                        "app.second-mapping=/second/*",
                        "app.second-load-on-startup=0"),
                CaseSpec.of("custom-register-first-slash", App.CUSTOM, "/ui",
                        UI, REGISTER_FIRST, "vaadin.urlMapping=/ui/"),
                // The order of the flow-issue-28055 project
                CaseSpec.of("custom-refresh-first-same", App.CUSTOM, "/ui", UI,
                        "vaadin.urlMapping=/ui/*"),
                CaseSpec.of("custom-refresh-first-unset", App.CUSTOM, "/ui", UI)
                        .limitation(),
                CaseSpec.of("custom-refresh-first-path-rules-unset", App.CUSTOM,
                        "/ui", UI, "app.path-rules-prefix=/ui")
                        // The path checker also keeps the old mapping
                        .limitation(Check.PUBLIC_INIT));
    }

    @AfterAll
    static void writeResults() throws Exception {
        String rows = Stream.of(bootCases(), mvcCases(), customCases())
                .flatMap(cases -> cases).map(CaseSpec::id).map(ROWS::get)
                .filter(Objects::nonNull).collect(Collectors.joining());
        Files.writeString(RESULTS, """
                | Case | Checks passed | Failed checks |
                |---|---|---|
                """ + rows);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource({ "bootCases", "mvcCases", "customCases" })
    void urlMapping(CaseSpec spec) throws Exception {
        assumeTrue(isSelected(spec));
        Map<Check, String> failures;
        int count;
        try (AppProcess app = AppProcess.start(spec)) {
            SecurityChecks checks = new SecurityChecks(spec, app);
            failures = checks.run();
            count = checks.count();
        } catch (IllegalStateException e) {
            addResult(spec, "the app does not start", "");
            throw e;
        }
        addResult(spec, (count - failures.size()) + "/" + count,
                failures.keySet().stream().map(Enum::name)
                        .collect(Collectors.joining(", ")));
        assertEquals(describe(spec.limitations().stream().sorted().toList()),
                describe(List.copyOf(failures.keySet())),
                () -> "Failed checks: " + failures);
    }

    private static boolean isSelected(CaseSpec spec) {
        String selected = System.getProperty("cases", "");
        return selected.isBlank() || Stream.of(selected.split(","))
                .anyMatch(start -> spec.id().startsWith(start.trim()));
    }

    private static String describe(List<Check> checks) {
        return checks.stream()
                .map(check -> check + " (" + check.description + ")")
                .collect(Collectors.joining("\n"));
    }

    private static void addResult(CaseSpec spec, String passed,
            String failed) {
        ROWS.put(spec.id(), "| " + spec.id() + " | " + passed + " | " + failed
                + " |\n");
    }
}
