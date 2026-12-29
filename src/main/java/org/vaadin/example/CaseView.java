package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;

/** Shows a component and a paragraph outside of it with the same CSS class. */
abstract class CaseView extends Div {

    CaseView(String title, String cssClass, boolean globalStyle,
            Component component) {
        Paragraph outside = new Paragraph("Outside the component: must be "
                + (globalStyle ? "red" : "black"));
        outside.setId("outside");
        outside.addClassName(cssClass);
        component.setId("component");
        add(new H2(title), component, outside);
    }
}
