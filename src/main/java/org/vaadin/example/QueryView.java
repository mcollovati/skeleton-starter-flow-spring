package org.vaadin.example;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

/** Shows the query parameters it was opened with. */
@Route("query")
public class QueryView extends Div implements BeforeEnterObserver {

    public QueryView() {
        setId("query-view");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        setText(event.getLocation().getQueryParameters().getParameters()
                .toString());
    }
}
