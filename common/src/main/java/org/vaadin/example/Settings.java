package org.vaadin.example;

import org.springframework.core.env.Environment;

/**
 * The settings of the reproducer, given as system properties. They select how
 * the <em>app</em> sets up its servlets. Vaadin does not know them.
 */
public final class Settings {

    /**
     * Replaces the {@code vaadinForwardingController} bean: {@code DECORATE}
     * wraps Vaadin's controller, {@code FORWARD} uses Spring's
     * {@code ServletForwardingController}, as Vaadin does without the PR.
     */
    public static final String CONTROLLER = "app.controller";

    /** Name of the Vaadin servlet that the app registers. */
    public static final String SERVLET_NAME = "app.servlet-name";

    /**
     * {@code true} or {@code false}: registers a second Vaadin servlet at
     * {@code /second/*}, with this value as the {@code rootMapping} argument of
     * {@code SpringServlet}. {@code false} is correct for this mapping.
     */
    public static final String SECOND_ROOT_FLAG = "app.second-servlet-root-flag";

    /** Load-on-startup of the second servlet, 5 (after the root one) by default. */
    public static final String SECOND_LOAD_ON_STARTUP = "app.second-load-on-startup";

    /** Load-on-startup of the servlets that the app registers. */
    public static final String LOAD_ON_STARTUP = "app.load-on-startup";

    private Settings() {
    }

    public static int loadOnStartup(Environment environment) {
        return environment.getProperty(LOAD_ON_STARTUP, Integer.class, 1);
    }
}
