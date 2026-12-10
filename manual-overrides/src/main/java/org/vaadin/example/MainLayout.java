package org.vaadin.example;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.RouterLayout;

/**
 * The main layout, with the override script as the documentation suggests.
 * It also has an add-on component whose module compiles strings while it
 * loads.
 */
@JsModule("./csp-overrides.js")
public class MainLayout extends VerticalLayout implements RouterLayout {

    public MainLayout() {
        // Navigates by path, so the build doesn't reach LazyView from here
        Button lazy = new Button("Lazy view",
                e -> e.getSource().getUI().get().navigate("lazy"));
        lazy.setId("to-lazy");
        add(new EagerAddon(), lazy);
    }
}
