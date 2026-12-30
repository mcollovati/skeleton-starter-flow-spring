package org.vaadin.example.ui;

import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinService;

/** Shows the configuration that the token file lookup ended up with. */
@Route
@JsModule("./ui-module.js")
public class MainView extends VerticalLayout {

    public MainView() {
        add(new H1("Token file in a jar"));
        Pre probe = new Pre(ConfigurationProbe
                .describe(VaadinService.getCurrent().getContext()));
        probe.setId("probe");
        add(probe);
    }
}
