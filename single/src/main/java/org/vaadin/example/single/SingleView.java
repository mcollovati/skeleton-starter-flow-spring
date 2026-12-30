package org.vaadin.example.single;

import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.InitParameters;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.startup.ApplicationConfiguration;

/** Shows the configuration that the token file lookup ended up with. */
@Route("")
@JsModule("./single-module.js")
public class SingleView extends VerticalLayout {

    public SingleView() {
        ApplicationConfiguration config = ApplicationConfiguration
                .get(VaadinService.getCurrent().getContext());
        add(new H1("Single module"));
        add(new Pre("PROBE projectFolder=" + config.getProjectFolder()
                + "\nPROBE nodeVersion=" + config.getStringProperty(
                        InitParameters.NODE_VERSION, "(default)")));
    }
}
