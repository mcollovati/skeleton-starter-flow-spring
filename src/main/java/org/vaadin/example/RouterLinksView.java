package org.vaadin.example;

import com.vaadin.flow.component.ClickNotifier;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.dom.DomListenerRegistration;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.VaadinSession;

/** Links of type {@link RouterLink}. */
@Route("router-links")
public class RouterLinksView extends VerticalLayout {

    public RouterLinksView() {
        setId("router-links-view");

        RouterLink newWindow = createLink("new-window", OtherView.class);
        newWindow.setTarget("_blank");

        RouterLink query = createLink("encoded-query", QueryView.class);
        query.setQueryParameters(QueryParameters.of("q", "a&b"));

        addClickListener(createLink("listener-plain", OtherView.class));
        addClickListener(createLink("listener-prevented", OtherView.class))
                .preventDefault();

        ClickableRouterLink clickable = new ClickableRouterLink();
        clickable.setText("component-listener");
        clickable.setId("component-listener");
        clickable.setRoute(OtherView.class);
        clickable.addClickListener(event -> {
            if (event.isFromClient() && event.getButton() == 0
                    && event.getClickCount() == 1) {
                VaadinSession.getCurrent().setAttribute(ListenersView.CLICKED,
                        "component-listener");
            }
        });
        add(clickable);
    }

    /** An application component that adds a click listener API to the link. */
    static class ClickableRouterLink extends RouterLink
            implements ClickNotifier<ClickableRouterLink> {
    }

    private RouterLink createLink(String id,
            Class<? extends Div> navigationTarget) {
        RouterLink link = new RouterLink(id, navigationTarget);
        link.setId(id);
        add(link);
        return link;
    }

    /** Reports the call the same way as {@link ListenersView}. */
    private static DomListenerRegistration addClickListener(RouterLink link) {
        String id = link.getId().orElseThrow();
        return link.getElement().addEventListener("click",
                event -> VaadinSession.getCurrent()
                        .setAttribute(ListenersView.CLICKED, id));
    }
}
