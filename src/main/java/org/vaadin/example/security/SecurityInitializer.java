package org.vaadin.example.security;

import org.springframework.security.web.context.AbstractSecurityWebApplicationInitializer;

/**
 * Registers the {@code springSecurityFilterChain} filter in the servlet
 * context. The filter chain itself is a bean of the context that
 * {@link org.vaadin.example.AppInitializer} creates.
 */
public class SecurityInitializer
        extends AbstractSecurityWebApplicationInitializer {
}
