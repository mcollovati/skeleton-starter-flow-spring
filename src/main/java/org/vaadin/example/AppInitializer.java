package org.vaadin.example;

import java.util.Collection;
import java.util.List;

import com.vaadin.flow.spring.VaadinMVCWebAppInitializer;

/**
 * Starts the Spring application context and registers the Vaadin servlet,
 * without Spring Boot.
 * <p>
 * Vaadin properties are read from the Spring environment, for example JVM
 * system properties: {@code -Dvaadin.url-mapping=/ui/*},
 * {@code -Dvaadin.urlMapping=/ui/*} or {@code -Dvaadin.load-on-startup=false}.
 */
public class AppInitializer extends VaadinMVCWebAppInitializer {

    @Override
    protected Collection<Class<?>> getConfigurationClasses() {
        return List.of(AppConfig.class);
    }
}
