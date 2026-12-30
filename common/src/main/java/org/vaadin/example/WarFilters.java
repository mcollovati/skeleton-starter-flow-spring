package org.vaadin.example;

import jakarta.servlet.FilterRegistration;
import jakarta.servlet.ServletContext;

import org.springframework.web.filter.ShallowEtagHeaderFilter;
import org.vaadin.example.probe.DispatchTrace;

/** Registers the filters of the apps without Spring Boot. */
public final class WarFilters {

    private WarFilters() {
    }

    public static void register(ServletContext servletContext) {
        FilterRegistration.Dynamic trace = servletContext
                .addFilter("dispatchTrace", new DispatchTrace());
        trace.setAsyncSupported(true);
        trace.addMappingForUrlPatterns(DispatchTrace.TYPES, false, "/*");

        // Wraps the response and writes it after the servlet has returned
        FilterRegistration.Dynamic etag = servletContext.addFilter("etag",
                new ShallowEtagHeaderFilter());
        etag.setAsyncSupported(true);
        etag.addMappingForUrlPatterns(null, true, "/probe/etag",
                "/ui/probe/etag");
    }
}
