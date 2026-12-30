package org.vaadin.example;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;

import java.util.Collection;
import java.util.List;

import com.vaadin.flow.spring.VaadinMVCWebAppInitializer;

/**
 * Spring MVC with Vaadin's helper. {@link VaadinMVCWebAppInitializer} refreshes
 * the application context first, which builds the security filter chain, and
 * registers the Vaadin servlet after that, from {@code vaadin.urlMapping}.
 */
public class AppInitializer extends VaadinMVCWebAppInitializer {

    @Override
    protected Collection<Class<?>> getConfigurationClasses() {
        return List.of(AppConfig.class);
    }

    /**
     * System property {@code app.extra-mapping}: one more mapping for the
     * servlet that Vaadin registered.
     */
    @Override
    public void onStartup(ServletContext servletContext)
            throws ServletException {
        super.onStartup(servletContext);
        String extraMapping = System.getProperty("app.extra-mapping");
        if (extraMapping != null) {
            servletContext.getServletRegistration("springServlet")
                    .addMapping(extraMapping);
        }
    }
}
