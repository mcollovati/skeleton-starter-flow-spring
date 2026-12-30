package org.vaadin.example.security;

import org.springframework.security.web.context.AbstractSecurityWebApplicationInitializer;

/**
 * Registers the Spring Security filter in the servlet context. The filter chain
 * is a bean of the root application context.
 */
public class SecurityInitializer
        extends AbstractSecurityWebApplicationInitializer {
}
