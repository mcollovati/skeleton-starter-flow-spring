package org.vaadin.example;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

/** One anchor for each {@link ContextPathCase}. */
@Route("context-path")
public class ContextPathView extends VerticalLayout {

    public ContextPathView() {
        for (ContextPathCase link : ContextPathCase.values()) {
            Anchor anchor = new Anchor(link.href, link.id());
            anchor.setId(link.id());
            add(anchor);
        }
    }
}
