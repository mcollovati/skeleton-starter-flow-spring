package org.vaadin.example.security;

import java.util.List;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.vaadin.example.views.LoginView;

import com.vaadin.flow.server.auth.AccessAnnotationChecker;
import com.vaadin.flow.server.auth.AnnotatedViewAccessChecker;
import com.vaadin.flow.server.auth.DefaultAccessCheckDecisionResolver;
import com.vaadin.flow.server.auth.NavigationAccessControl;
import com.vaadin.flow.spring.security.AuthenticationContext;
import com.vaadin.flow.spring.security.NavigationAccessControlInitializer;
import com.vaadin.flow.spring.security.RequestUtil;
import com.vaadin.flow.spring.security.SpringNavigationAccessControl;
import com.vaadin.flow.spring.security.VaadinAwareSecurityContextHolderStrategy;
import com.vaadin.flow.spring.security.VaadinDefaultRequestCache;
import com.vaadin.flow.spring.security.VaadinRolePrefixHolder;
import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;

/**
 * Spring Security with {@link VaadinSecurityConfigurer}, without Spring Boot.
 * <p>
 * The Boot auto-configuration ({@code SpringSecurityAutoConfiguration}) can
 * not be used here, so this class creates the beans that
 * {@link VaadinSecurityConfigurer} looks up. vaadin/flow#27805 makes
 * {@link RequestUtil} work without Boot; creating these beans for the
 * application is left for a follow-up of that PR.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain vaadinSecurityFilterChain(HttpSecurity http)
            throws Exception {
        return http.with(VaadinSecurityConfigurer.vaadin(),
                vaadin -> vaadin.loginView(LoginView.class)).build();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return Users.create();
    }

    // Beans that SpringSecurityAutoConfiguration creates in a Boot app

    /**
     * Before vaadin/flow#27805 this bean can not be created without Boot:
     * {@code RequestUtil} autowires Boot's {@code ServletRegistrationBean}.
     */
    @Bean
    public RequestUtil requestUtil() {
        return new RequestUtil();
    }

    @Bean
    public NavigationAccessControl navigationAccessControl() {
        return new SpringNavigationAccessControl(
                List.of(new AnnotatedViewAccessChecker(
                        new AccessAnnotationChecker())),
                new DefaultAccessCheckDecisionResolver());
    }

    @Bean
    public NavigationAccessControlInitializer navigationAccessControlInitializer(
            NavigationAccessControl accessControl) {
        return new NavigationAccessControlInitializer(accessControl);
    }

    @Bean
    public VaadinDefaultRequestCache vaadinDefaultRequestCache() {
        return new VaadinDefaultRequestCache();
    }

    @Bean
    public VaadinRolePrefixHolder vaadinRolePrefixHolder() {
        return new VaadinRolePrefixHolder(null);
    }

    @Bean
    public SecurityContextHolderStrategy securityContextHolderStrategy() {
        return new VaadinAwareSecurityContextHolderStrategy();
    }

    @Bean
    public SmartInitializingSingleton securityContextHolderStrategyInitializer(
            SecurityContextHolderStrategy strategy) {
        return () -> SecurityContextHolder.setContextHolderStrategy(strategy);
    }

    @Bean
    public AuthenticationContext authenticationContext(
            SecurityContextHolderStrategy strategy) {
        return new AuthenticationContext(strategy);
    }
}
