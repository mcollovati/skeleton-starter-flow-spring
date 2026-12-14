package org.vaadin.example.security;

import java.security.Principal;
import java.util.function.Function;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.vaadin.example.views.AdminView;

import com.vaadin.flow.server.auth.AccessAnnotationChecker;

/**
 * Profile {@code override}: the app's own {@link AccessAnnotationChecker}
 * replaces the {@code @Fallback} bean of {@code SpringSecurityConfiguration}.
 * It denies {@link AdminView} to everyone, also to admin. Without the profile,
 * admin can open it.
 */
@Configuration
@Profile("override")
public class OverrideConfig {

    @Bean
    public AccessAnnotationChecker customAccessAnnotationChecker() {
        return new AccessAnnotationChecker() {
            @Override
            public boolean hasAccess(Class<?> cls, Principal principal,
                    Function<String, Boolean> roleChecker) {
                return cls != AdminView.class
                        && super.hasAccess(cls, principal, roleChecker);
            }
        };
    }
}
