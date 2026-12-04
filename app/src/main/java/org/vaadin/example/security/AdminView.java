package org.vaadin.example.security;

import org.vaadin.example.MainLayout;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;

import jakarta.annotation.security.RolesAllowed;

@Route(value = "admin", layout = MainLayout.class)
@PageTitle("Admin")
@RolesAllowed("ADMIN")
public class AdminView extends VerticalLayout {

    public AdminView(AuthenticationContext authentication) {
        add(new H2("Admin"));
        Span user = new Span("Logged in as "
                + authentication.getPrincipalName().orElse("?"));
        user.setId("admin-user");
        add(new Paragraph("Only users with the ADMIN role see this view."),
                user);
        Button logout = new Button("Log out", e -> authentication.logout());
        logout.setId("logout");
        add(logout);
    }
}
