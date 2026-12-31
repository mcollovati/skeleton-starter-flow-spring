package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.breadcrumbs.Breadcrumbs;
import com.vaadin.flow.component.breadcrumbs.BreadcrumbsItem;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.dom.DomListenerRegistration;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;

/** Two links with a DOM click listener for each {@link ListenerLink}. */
@Route("listeners")
public class ListenersView extends VerticalLayout {

    /** The session attribute with the id of the link that was clicked last. */
    static final String CLICKED = "clicked-link";

    public ListenersView() {
        setId("listeners-view");
        for (ListenerLink link : ListenerLink.values()) {
            addLink(link, false);
            addLink(link, true);
        }
    }

    private void addLink(ListenerLink link, boolean preventDefault) {
        String id = link.id(preventDefault);
        Component clickable = switch (link) {
        case BREADCRUMBS -> {
            BreadcrumbsItem item = new BreadcrumbsItem(id, link.href);
            Breadcrumbs breadcrumbs = new Breadcrumbs(Breadcrumbs.Mode.MANUAL);
            breadcrumbs.setId(id + "-parent");
            breadcrumbs.add(item, new BreadcrumbsItem("Current"));
            add(breadcrumbs);
            yield item;
        }
        case SIDE_NAV -> {
            SideNavItem item = new SideNavItem(id, link.href);
            SideNav sideNav = new SideNav();
            sideNav.setId(id + "-parent");
            sideNav.addItem(item);
            add(sideNav);
            yield item;
        }
        default -> {
            Anchor anchor = new Anchor(link.href, id);
            anchor.setRouterIgnore(link == ListenerLink.ANCHOR_ROUTER_IGNORE);
            anchor.setDownload(link == ListenerLink.ANCHOR_DOWNLOAD);
            if (link == ListenerLink.ANCHOR_BLANK) {
                anchor.setTarget(AnchorTarget.BLANK);
            }
            add(anchor);
            yield anchor;
        }
        };
        clickable.setId(id);
        DomListenerRegistration registration = clickable.getElement()
                .addEventListener("click", event -> VaadinSession.getCurrent()
                        .setAttribute(CLICKED, id));
        if (preventDefault) {
            registration.preventDefault();
        }
    }
}
