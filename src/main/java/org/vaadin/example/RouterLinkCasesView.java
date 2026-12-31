package org.vaadin.example;

import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

/** One {@link RouterLink} for each {@link RouterLinkCase}. */
@Route("router-link-cases")
public class RouterLinkCasesView extends VerticalLayout {

    public RouterLinkCasesView() {
        setId("router-link-cases-view");
        for (RouterLinkCase linkCase : RouterLinkCase.values()) {
            RouterLink link = new RouterLink();
            link.setText(linkCase.id());
            link.setId(linkCase.id());
            linkCase.setup.accept(link);
            add(link);
        }
    }
}
