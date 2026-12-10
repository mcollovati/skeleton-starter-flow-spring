package org.vaadin.example;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

/** A route that isn't loaded at startup, with its own add-on component. */
@Route(value = "lazy", layout = MainLayout.class)
public class LazyView extends VerticalLayout {

    public LazyView() {
        Span title = new Span("Lazy view");
        title.setId("lazy-view");
        add(title, new LazyAddon());
    }
}
