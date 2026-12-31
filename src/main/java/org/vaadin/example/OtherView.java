package org.vaadin.example;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

/** The route with the same path as {@code https://vaadin.com/other}. */
@Route("other")
public class OtherView extends Div {

    static final String TEXT = "Other view of the application";

    public OtherView() {
        setId("other-view");
        setText(TEXT);
    }
}
