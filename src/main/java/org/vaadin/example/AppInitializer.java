package org.vaadin.example;

import java.util.Collection;
import java.util.List;

import com.vaadin.flow.spring.VaadinMVCWebAppInitializer;

/**
 * Vaadin's helper for Spring MVC without Spring Boot. With the default root
 * mapping it maps the {@code DispatcherServlet} to {@code /*}.
 */
public class AppInitializer extends VaadinMVCWebAppInitializer {

    @Override
    protected Collection<Class<?>> getConfigurationClasses() {
        return List.of(AppConfig.class);
    }
}
