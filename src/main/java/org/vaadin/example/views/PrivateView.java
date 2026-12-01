package org.vaadin.example.views;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

import jakarta.annotation.security.PermitAll;

/**
 * A view that needs a login, to check the login page and the page after the
 * login under the policy.
 */
@Route("private")
@PermitAll
public class PrivateView extends VerticalLayout {

    public PrivateView() {
        H1 title = new H1("Logged in");
        title.setId("private-title");
        add(title, new Paragraph("This view needs a login."));
    }
}
