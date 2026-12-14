package org.vaadin.example.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

/**
 * The users of the reproducer: user / user and admin / admin.
 */
public final class Users {

    private Users() {
    }

    @SuppressWarnings("deprecation")
    public static UserDetailsService create() {
        return new InMemoryUserDetailsManager(
                User.withDefaultPasswordEncoder().username("user")
                        .password("user").roles("USER").build(),
                User.withDefaultPasswordEncoder().username("admin")
                        .password("admin").roles("USER", "ADMIN").build());
    }
}
