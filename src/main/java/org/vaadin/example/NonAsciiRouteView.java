package org.vaadin.example;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

/** A view with a non-ASCII character in its route. */
@Route("\u00fcber")
public class NonAsciiRouteView extends Div {

    static final String TEXT = "Non-ASCII route";

    public NonAsciiRouteView() {
        setId("non-ascii-route-view");
        setText(TEXT);
    }
}
