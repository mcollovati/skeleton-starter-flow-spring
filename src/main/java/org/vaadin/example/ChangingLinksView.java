package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.breadcrumbs.Breadcrumbs;
import com.vaadin.flow.component.breadcrumbs.BreadcrumbsItem;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

/**
 * Links to {@link OtherView} with a click listener that changes the link. The
 * browser follows the link as it was when it was clicked.
 */
@Route("changing-links")
public class ChangingLinksView extends VerticalLayout {

    enum Type {
        ANCHOR, BREADCRUMBS, SIDE_NAV, ROUTER_LINK
    }

    /** What the click listener does with the link. */
    enum Change {
        DISABLE, HIDE, REMOVE, OTHER_HREF
    }

    private static final String HREF = "other";
    private static final String NEW_HREF = "query?q=changed";

    public ChangingLinksView() {
        setId("changing-links-view");
        for (Type type : Type.values()) {
            for (Change change : Change.values()) {
                addLink(type, change);
            }
        }
    }

    static String id(Type type, Change change) {
        return (type + "-" + change).toLowerCase().replace('_', '-');
    }

    private void addLink(Type type, Change change) {
        String id = id(type, change);
        switch (type) {
        case ANCHOR -> {
            Anchor anchor = new Anchor(HREF, id);
            add(anchor);
            changeOnClick(anchor, id, change, () -> anchor.setHref(NEW_HREF));
        }
        case BREADCRUMBS -> {
            BreadcrumbsItem item = new BreadcrumbsItem(id, HREF);
            Breadcrumbs breadcrumbs = new Breadcrumbs(Breadcrumbs.Mode.MANUAL);
            breadcrumbs.setId(id + "-parent");
            breadcrumbs.add(item, new BreadcrumbsItem("Current"));
            add(breadcrumbs);
            changeOnClick(item, id, change, () -> item.setPath(NEW_HREF));
        }
        case SIDE_NAV -> {
            SideNavItem item = new SideNavItem(id, HREF);
            SideNav sideNav = new SideNav();
            sideNav.setId(id + "-parent");
            sideNav.addItem(item);
            add(sideNav);
            changeOnClick(item, id, change, () -> item.setPath(NEW_HREF));
        }
        case ROUTER_LINK -> {
            RouterLink link = new RouterLink(id, OtherView.class);
            add(link);
            changeOnClick(link, id, change, () -> {
                link.setRoute(QueryView.class);
                link.setQueryParameters(QueryParameters.of("q", "changed"));
            });
        }
        }
    }

    private static void changeOnClick(Component link, String id, Change change,
            Runnable changeHref) {
        link.setId(id);
        link.getElement().addEventListener("click", event -> {
            switch (change) {
            case DISABLE -> link.getElement().setEnabled(false);
            case HIDE -> link.setVisible(false);
            case REMOVE -> link.removeFromParent();
            case OTHER_HREF -> changeHref.run();
            }
        });
    }
}
