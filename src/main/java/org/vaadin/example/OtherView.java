package org.vaadin.example;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

@Route("other")
public class OtherView extends Div {
    public OtherView() {
        setId("other");
        setText("other view");
    }
}
