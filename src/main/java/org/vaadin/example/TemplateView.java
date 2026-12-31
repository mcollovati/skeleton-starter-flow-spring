package org.vaadin.example;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

/** Shows the route parameter it was opened with. */
@Route("template/:id")
public class TemplateView extends Div implements BeforeEnterObserver {

    public TemplateView() {
        setId("template-view");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        setText(event.getRouteParameters().get("id").orElse(""));
    }
}
