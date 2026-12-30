package org.vaadin.example.tests;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.vaadin.example.tests.CaseSpec.App;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * All cases. Each one starts an app and runs every {@link Check} that applies.
 * The results are also written to {@code tests/target/results.md}.
 * <p>
 * Run some cases only: {@code -Dcases=boot-default,custom}. Each value is the
 * start of a case id.
 */
class DirectServletIT {

    private static final Path RESULTS = Path.of("target", "results.md");
    private static final Map<String, String> ROWS = new ConcurrentHashMap<>();

    static Stream<CaseSpec> cases() {
        return Stream.of(bootCases(App.BOOT, "boot-"),
                bootCases(App.BOOT_WAR, "bootwar-"),
                hillaCases(App.HILLA, "hilla-"),
                hillaCases(App.HILLA_WAR, "hillawar-"),
                mvcCases(App.MVC, "mvc-"),
                mvcCases(App.MVC_JETTY, "mvcjetty-"),
                customCases(App.CUSTOM, "custom-"),
                customCases(App.CUSTOM_JETTY, "customjetty-"))
                .flatMap(cases -> cases);
    }

    private static Stream<CaseSpec> bootCases(App app, String id) {
        return Stream.of(CaseSpec.of(id + "default", app, ""),
                CaseSpec.of(id + "lazy", app, "",
                        "vaadin.load-on-startup=false"),
                CaseSpec.of(id + "async-off", app, "",
                        "vaadin.async-supported=false"),
                CaseSpec.of(id + "virtual-threads", app, "",
                        "spring.threads.virtual.enabled=true"),
                CaseSpec.of(id + "ui", app, "/ui", "vaadin.url-mapping=/ui/*"),
                // The app registers the Vaadin servlet, like in the docs
                CaseSpec.of(id + "own-servlet", app, "",
                        "app.servlet-name=springServlet"),
                CaseSpec.of(id + "own-servlet-lazy", app, "",
                        "app.servlet-name=springServlet",
                        "vaadin.load-on-startup=false"),
                CaseSpec.of(id + "own-servlet-renamed", app, "",
                        "app.servlet-name=myServlet"),
                // The app replaces the vaadinForwardingController bean
                CaseSpec.of(id + "decorated-controller", app, "",
                        "app.controller=DECORATE"),
                CaseSpec.of(id + "forwarding-controller", app, "",
                        "app.controller=FORWARD"),
                // A second Vaadin servlet at /second/*
                CaseSpec.of(id + "second-servlet", app, "",
                        "app.second-servlet-root-flag=false"),
                CaseSpec.of(id + "second-servlet-root-flag", app, "",
                        "app.second-servlet-root-flag=true"),
                // The same, but the second servlet starts before the root one
                CaseSpec.of(id + "second-first", app, "",
                        "app.second-servlet-root-flag=false",
                        "app.second-load-on-startup=0"),
                CaseSpec.of(id + "second-first-root-flag", app, "",
                        "app.second-servlet-root-flag=true",
                        "app.second-load-on-startup=0"),
                CaseSpec.of(id + "second-first-renamed", app, "",
                        "app.servlet-name=myServlet",
                        "app.second-servlet-root-flag=false",
                        "app.second-load-on-startup=0"));
    }

    private static Stream<CaseSpec> hillaCases(App app, String id) {
        return Stream.of(CaseSpec.of(id + "default", app, ""),
                CaseSpec.of(id + "lazy", app, "",
                        "vaadin.load-on-startup=false"),
                CaseSpec.of(id + "async-off", app, "",
                        "vaadin.async-supported=false"),
                CaseSpec.of(id + "ui", app, "/ui",
                        "vaadin.url-mapping=/ui/*"),
                CaseSpec.of(id + "dispatcher-star", app, "",
                        "app.dispatcher-mapping=/*"));
    }

    private static Stream<CaseSpec> mvcCases(App app, String id) {
        return Stream.of(CaseSpec.of(id + "default", app, ""),
                CaseSpec.of(id + "lazy", app, "",
                        "vaadin.load-on-startup=false"),
                CaseSpec.of(id + "async-off", app, "",
                        "vaadin.async-supported=false"),
                CaseSpec.of(id + "ui", app, "/ui", "vaadin.url-mapping=/ui/*"),
                CaseSpec.of(id + "decorated-controller", app, "",
                        "app.controller=DECORATE"),
                CaseSpec.of(id + "forwarding-controller", app, "",
                        "app.controller=FORWARD"));
    }

    private static Stream<CaseSpec> customCases(App app, String id) {
        String dispatcherRoot = "app.layout=DISPATCHER_ROOT";
        return Stream.of(
                // The servlets of the flow-issue-28055 project
                CaseSpec.of(id + "ui", app, "/ui",
                        "vaadin.urlMapping=/ui/*"),
                CaseSpec.of(id + "root", app, "", "app.layout=ROOT"),
                CaseSpec.of(id + "root-lazy", app, "", "app.layout=ROOT",
                        "app.load-on-startup=-1"),
                CaseSpec.of(id + "root-default-name", app, "",
                        "app.layout=ROOT", "app.servlet-name=springServlet"),
                // The root mapping of Vaadin, written by hand
                CaseSpec.of(id + "dispatcher-root", app, "", dispatcherRoot,
                        "app.servlet-name=springServlet"),
                CaseSpec.of(id + "dispatcher-root-lazy", app, "",
                        dispatcherRoot, "app.servlet-name=springServlet",
                        "app.load-on-startup=-1"),
                CaseSpec.of(id + "dispatcher-root-renamed", app, "",
                        dispatcherRoot, "app.servlet-name=myServlet"));
    }

    @AfterAll
    static void writeResults() throws Exception {
        Files.writeString(RESULTS, """
                | Case | Checks passed | Failed checks |
                |---|---|---|
                """ + cases().map(CaseSpec::id).map(ROWS::get)
                .filter(Objects::nonNull).collect(Collectors.joining()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void directServlet(CaseSpec spec) throws Exception {
        assumeTrue(isSelected(spec));
        Map<Check, String> failures;
        int count;
        try (AppProcess app = AppProcess.start(spec)) {
            Checks checks = new Checks(spec, app);
            failures = checks.run();
            count = checks.count();
        } catch (IllegalStateException e) {
            addResult(spec, "the app does not start", "");
            throw e;
        }
        addResult(spec, (count - failures.size()) + "/" + count,
                failures.keySet().stream()
                        .map(check -> spec.knownFailures().contains(check)
                                ? check + " (known)"
                                : check.name())
                        .collect(Collectors.joining(", ")));
        failures.keySet().removeAll(spec.knownFailures());
        assertTrue(failures.isEmpty(), () -> failures.entrySet().stream()
                .map(entry -> "\n" + entry.getKey() + " ("
                        + entry.getKey().description + "): "
                        + entry.getValue())
                .collect(Collectors.joining()));
    }

    private static boolean isSelected(CaseSpec spec) {
        String selected = System.getProperty("cases", "");
        return selected.isBlank() || Stream.of(selected.split(","))
                .anyMatch(start -> spec.id().startsWith(start.trim()));
    }

    private static void addResult(CaseSpec spec, String passed,
            String failed) {
        ROWS.put(spec.id(), "| " + spec.id() + " | " + passed + " | " + failed
                + " |\n");
    }
}
