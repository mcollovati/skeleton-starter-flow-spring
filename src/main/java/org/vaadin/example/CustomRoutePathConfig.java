package org.vaadin.example;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.vaadin.example.views.LoginView;

import com.vaadin.flow.router.DefaultRoutePathProvider;
import com.vaadin.flow.router.RoutePathProvider;

/**
 * A custom {@link RoutePathProvider}, turned on with the
 * {@code custom-route-path} profile: {@code LoginView} is served at
 * {@code /signin} instead of {@code /login}. Used to check that the login
 * path that {@code VaadinSecurityConfigurer.loginView(...)} computes when
 * the filter chain is built uses this provider, also in a war deployment.
 */
@Configuration
@Profile("custom-route-path")
public class CustomRoutePathConfig {

    @Bean
    RoutePathProvider routePathProvider() {
        DefaultRoutePathProvider defaultProvider = new DefaultRoutePathProvider();
        return navigationTarget -> navigationTarget == LoginView.class
                ? "signin"
                : defaultProvider.getRoutePath(navigationTarget);
    }
}
