package org.vaadin.example;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;

/** Shows the path parameter it was opened with, a single segment. */
@Route("plain")
public class PlainParameterView extends Div implements HasUrlParameter<String> {

    public PlainParameterView() {
        setId("plain-view");
    }

    @Override
    public void setParameter(BeforeEvent event, String parameter) {
        setText(parameter);
    }
}
