package org.vaadin.example;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;

/**
 * Shows which click listener of {@link ListenersView} or
 * {@link RouterLinksView} was called last in this session, for the browser
 * tests.
 */
@Route("clicked")
public class ClickedView extends Div {

    public ClickedView() {
        setId("clicked-view");
        setText("clicked: " + VaadinSession.getCurrent()
                .getAttribute(ListenersView.CLICKED));
    }
}
