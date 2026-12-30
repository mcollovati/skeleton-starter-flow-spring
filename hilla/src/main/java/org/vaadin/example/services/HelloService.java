package org.vaadin.example.services;

import jakarta.annotation.security.PermitAll;

import java.time.Duration;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import reactor.core.publisher.Flux;

import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.hilla.BrowserCallable;

/** Called by the React views. */
@BrowserCallable
@AnonymousAllowed
public class HelloService {

    public String sayHello(String name) {
        return "Hello " + name;
    }

    @PermitAll
    public String userName() {
        return SecurityContextHolder.getContext().getAuthentication()
                .getName();
    }

    public record UserInfo(String name) {
    }

    /** For {@code auth.ts}: the user, or {@code null} without login. */
    public UserInfo currentUser() {
        Authentication user = SecurityContextHolder.getContext()
                .getAuthentication();
        return user == null || user instanceof AnonymousAuthenticationToken
                ? null
                : new UserInfo(user.getName());
    }

    /** Uses the push connection of Hilla, {@code /HILLA/push}. */
    public Flux<String> ticks() {
        return Flux.interval(Duration.ofMillis(300)).take(3)
                .map(tick -> "Tick " + (tick + 1));
    }
}
