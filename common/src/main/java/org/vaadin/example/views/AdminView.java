package org.vaadin.example.views;

import jakarta.annotation.security.RolesAllowed;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

/**
 * View for the ADMIN role only. The user "user" must not get it.
 */
@Route("admin")
@RolesAllowed("ADMIN")
public class AdminView extends VerticalLayout {

    public AdminView() {
        setId("admin-view");
        add(new H1("Admin view"));
    }
}
