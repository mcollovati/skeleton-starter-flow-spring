package org.vaadin.example.views;

import jakarta.annotation.security.PermitAll;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;

/**
 * View for every logged-in user. An anonymous user must be sent to the login
 * view. The logout button uses {@link AuthenticationContext#logout()}.
 */
@Route("private")
@PermitAll
public class PrivateView extends VerticalLayout {

    public PrivateView(AuthenticationContext authenticationContext) {
        setId("private-view");
        Paragraph user = new Paragraph("User: " + authenticationContext
                .getPrincipalName().orElse("<none>"));
        user.setId("private-user");
        Paragraph result = new Paragraph();
        result.setId("private-result");
        Button button = new Button("Server round trip",
                e -> result.setText("Round trip OK"));
        button.setId("private-button");
        Button logout = new Button("Log out",
                e -> authenticationContext.logout());
        logout.setId("logout");
        add(new H1("Private view"), user, button, result, logout);
    }
}
