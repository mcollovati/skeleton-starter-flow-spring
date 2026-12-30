package org.vaadin.example;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;

import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;

import com.vaadin.flow.spring.SpringServlet;

/**
 * The settings of the reproducer. They tell the <em>app</em> how to register
 * the Vaadin servlet. Vaadin does not know them: it only knows its own
 * {@code vaadin.urlMapping} property.
 */
public final class ServletMappings {

    /**
     * Comma-separated mappings of the Vaadin servlet that the app registers.
     */
    public static final String SERVLET_MAPPING = "app.servlet-mapping";

    /**
     * Load-on-startup of that servlet, 1 by default. A negative value starts
     * it on the first request.
     */
    public static final String LOAD_ON_STARTUP = "app.load-on-startup";

    /** Mapping of a second Vaadin servlet. There is none by default. */
    public static final String SECOND_MAPPING = "app.second-mapping";

    /** Load-on-startup of the second servlet, 5 by default. */
    public static final String SECOND_LOAD_ON_STARTUP = "app.second-load-on-startup";

    private ServletMappings() {
    }

    public static String[] get(Environment environment, String defaultValue) {
        return environment.getProperty(SERVLET_MAPPING, defaultValue)
                .split(",");
    }

    public static int loadOnStartup(Environment environment) {
        return environment.getProperty(LOAD_ON_STARTUP, Integer.class, 1);
    }

    /** Registers the second Vaadin servlet, if the case has one. */
    public static void addSecondServlet(ServletContext servletContext,
            ApplicationContext context, Environment environment) {
        String mapping = environment.getProperty(SECOND_MAPPING);
        if (mapping == null) {
            return;
        }
        ServletRegistration.Dynamic second = servletContext.addServlet(
                "secondVaadinServlet", new SpringServlet(context, false));
        second.addMapping(mapping);
        second.setAsyncSupported(true);
        second.setLoadOnStartup(environment.getProperty(SECOND_LOAD_ON_STARTUP,
                Integer.class, 5));
    }
}
