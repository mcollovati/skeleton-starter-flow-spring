package org.vaadin.example;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;

import java.util.Collection;
import java.util.List;

import com.vaadin.flow.spring.VaadinMVCWebAppInitializer;

/**
 * Spring MVC with Vaadin's helper, which registers the Vaadin servlet and, for
 * the root mapping, the {@code DispatcherServlet}.
 */
public class AppInitializer extends VaadinMVCWebAppInitializer {

    @Override
    protected Collection<Class<?>> getConfigurationClasses() {
        return List.of(AppConfig.class);
    }

    @Override
    public void onStartup(ServletContext servletContext)
            throws ServletException {
        super.onStartup(servletContext);
        WarFilters.register(servletContext);
    }
}
