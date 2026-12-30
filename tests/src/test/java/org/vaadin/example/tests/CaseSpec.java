package org.vaadin.example.tests;

import java.io.File;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * One case: an app, the prefix of the Vaadin servlet, and the system properties
 * of the app.
 */
record CaseSpec(String id, App app, String prefix,
        Map<String, String> properties) {

    enum Container {
        /** Tomcat of {@code java -jar}, no launcher. */
        EMBEDDED(null, null),
        TOMCAT(TomcatLauncher.class, "tomcat"),
        JETTY(JettyLauncher.class, "jetty");

        final Class<?> launcher;
        private final String name;

        Container(Class<?> launcher, String name) {
            this.launcher = launcher;
            this.name = name;
        }

        /** The test class path without the jars of the other container. */
        String classPath() {
            boolean tomcat = this == TOMCAT;
            return Stream.of(System.getProperty("java.class.path")
                    .split(File.pathSeparator))
                    .filter(entry -> tomcat
                            ? !entry.contains("jetty")
                                    && !entry.contains("jakarta.servlet-api")
                                    && !entry.contains("jakarta.websocket")
                            : !entry.contains("tomcat-embed"))
                    .collect(Collectors.joining(File.pathSeparator));
        }
    }

    enum App {
        /** Spring Boot, {@code java -jar}. */
        BOOT("boot", "", Container.EMBEDDED),
        /** The same Spring Boot war in a standalone Tomcat. */
        BOOT_WAR("boot", "/app", Container.TOMCAT),
        /** Spring Boot with Hilla, {@code java -jar}. */
        HILLA("hilla", "", Container.EMBEDDED),
        /** The same war in a standalone Tomcat. */
        HILLA_WAR("hilla", "/app", Container.TOMCAT),
        /** {@code VaadinMVCWebAppInitializer}, no Spring Boot. */
        MVC("mvc", "/app", Container.TOMCAT),
        MVC_JETTY("mvc", "/app", Container.JETTY),
        /** Own {@code WebApplicationInitializer}, no Spring Boot. */
        CUSTOM("custom", "/app", Container.TOMCAT),
        CUSTOM_JETTY("custom", "/app", Container.JETTY);

        final String module;
        final String contextPath;
        final Container container;
        final boolean executable;

        boolean isBoot() {
            return module.equals("boot") || module.equals("hilla");
        }

        App(String module, String contextPath, Container container) {
            this.module = module;
            this.contextPath = contextPath;
            this.container = container;
            this.executable = container == Container.EMBEDDED;
        }
    }

    static CaseSpec of(String id, App app, String prefix,
            String... properties) {
        Map<String, String> map = new LinkedHashMap<>();
        Arrays.stream(properties).map(property -> property.split("=", 2))
                .forEach(parts -> map.put(parts[0], parts[1]));
        return new CaseSpec(id, app, prefix, map);
    }

    boolean has(String property) {
        return properties.containsKey(property);
    }

    String get(String property) {
        return properties.getOrDefault(property, "");
    }

    /**
     * Whether requests support async. In Boot with the root mapping, the PR
     * documents that {@code vaadin.async-supported} no longer matters: the
     * setting of the {@code DispatcherServlet} does.
     */
    boolean asyncExpected() {
        return !get("vaadin.async-supported").equals("false")
                || app.isBoot() && prefix.isEmpty();
    }

    /** Checks that fail with and without the PR, for another reason. */
    Set<Check> knownFailures() {
        Set<Check> known = EnumSet.noneOf(Check.class);
        if (app.module.equals("mvc") && prefix.isEmpty()
                || get("app.layout").equals("ROOT")
                || get("app.dispatcher-mapping").equals("/*")) {
            // A servlet at /* reports the path with a leading slash, and
            // HandlerHelper.isUploadRequest does not expect it. So the CSRF
            // filter blocks uploads.
            known.add(Check.UPLOAD);
            known.add(Check.UPLOAD_MULTIPART);
        }
        if (!asyncExpected()) {
            // Long polling needs async. Atmosphere also logs an exception for the
            // open request when the app stops.
            known.add(Check.PUSH_LONG_POLLING);
            known.add(Check.STOP);
        }
        if (app.module.equals("hilla") && !prefix.isEmpty()) {
            // RouteUtil of Hilla compares the path with /ui to the view name, so
            // it does not know that the React view is public
            known.add(Check.HILLA_VIEW);
        }
        if (get("app.controller").equals("FORWARD")
                && app.container != Container.JETTY) {
            // The app itself forwards, and Tomcat ends the response after it
            known.add(Check.WRAPPER_FILTER);
        }
        if (get("app.layout").equals("ROOT")
                && get("app.servlet-name").equals("springServlet")) {
            // Found by its name, so Spring MVC forwards unknown paths to it
            known.add(Check.API_UNKNOWN);
        }
        return known;
    }

    /** The Vaadin servlet starts with the first request, not with the app. */
    boolean lazy() {
        return get("vaadin.load-on-startup").equals("false")
                || get("app.load-on-startup").equals("-1");
    }

    /** Spring MVC receives the requests of Vaadin and passes them on. */
    boolean throughSpringMvc() {
        return prefix.isEmpty() && !get("app.layout").equals("ROOT");
    }

    @Override
    public String toString() {
        return id + " " + properties;
    }
}
