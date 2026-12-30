package org.vaadin.example.tests;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * One case: an app, its settings, the real prefix of the Vaadin servlet, and
 * the checks that a documented limitation makes fail.
 */
record CaseSpec(String id, App app, String prefix,
        Map<String, String> properties, Set<Check> limitations,
        boolean warningExpected) {

    enum App {
        /** Spring Boot, {@code java -jar}. */
        BOOT("boot", "", true),
        /** The same Spring Boot war in a standalone Tomcat. */
        BOOT_WAR("boot", "/app", false),
        /** {@code VaadinMVCWebAppInitializer}, no Spring Boot. */
        MVC("mvc", "/app", false),
        /** Own {@code WebApplicationInitializer}, no Spring Boot. */
        CUSTOM("custom", "/app", false);

        final String module;
        final String contextPath;
        final boolean executable;

        App(String module, String contextPath, boolean executable) {
            this.module = module;
            this.contextPath = contextPath;
            this.executable = executable;
        }
    }

    static CaseSpec of(String id, App app, String prefix,
            String... properties) {
        Map<String, String> map = new LinkedHashMap<>();
        Arrays.stream(properties).map(property -> property.split("=", 2))
                .forEach(parts -> map.put(parts[0], parts[1]));
        return new CaseSpec(id, app, prefix, map, Set.of(), false);
    }

    /**
     * The filter chain is built before the servlet mapping is known, and
     * {@code vaadin.urlMapping} does not match the servlet. The PR documents
     * that the login page and the static files then use the wrong path, and that
     * a warning is logged. Nobody can log in, so the checks of a logged-in user
     * fail too.
     */
    CaseSpec limitation(Check... others) {
        Set<Check> failing = EnumSet.of(Check.PRIVATE_REDIRECT,
                Check.STATIC_FILE, Check.LOGIN, Check.LOGIN_DEFAULT_TARGET,
                Check.PRIVATE_VIEW, Check.ADMIN_DENIED, Check.ADMIN_VIEW);
        if (app == App.CUSTOM) {
            failing.add(Check.REST_API);
        }
        failing.addAll(Arrays.asList(others));
        return new CaseSpec(id, app, prefix, properties, failing, true);
    }

    @Override
    public String toString() {
        return id + " " + properties;
    }
}
