package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.breadcrumbs.Breadcrumbs;
import com.vaadin.flow.component.breadcrumbs.BreadcrumbsItem;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Route;

/** One link for each {@link LinkCase}. */
@Route("links")
public class LinksView extends VerticalLayout {

    public LinksView() {
        for (LinkCase link : LinkCase.values()) {
            add(createLink(link));
        }
    }

    private static Component createLink(LinkCase link) {
        String text = link.id();
        return switch (link.type) {
        case ANCHOR, ANCHOR_ROUTER_IGNORE, ANCHOR_BLANK -> {
            Anchor anchor = new Anchor(link.href(), text);
            anchor.setId(link.id());
            anchor.setRouterIgnore(
                    link.type == LinkCase.Type.ANCHOR_ROUTER_IGNORE);
            if (link.type == LinkCase.Type.ANCHOR_BLANK) {
                anchor.setTarget(AnchorTarget.BLANK);
            }
            yield anchor;
        }
        case BREADCRUMBS -> {
            Breadcrumbs breadcrumbs = new Breadcrumbs(Breadcrumbs.Mode.MANUAL);
            BreadcrumbsItem item = new BreadcrumbsItem(text, link.href());
            item.setId(link.id());
            breadcrumbs.setId(link.id() + "-trail");
            breadcrumbs.add(item, new BreadcrumbsItem("Current"));
            yield breadcrumbs;
        }
        case SIDE_NAV -> {
            SideNavItem item = new SideNavItem(text);
            item.setUnsafePath(link.href());
            item.setId(link.id());
            SideNav sideNav = new SideNav();
            sideNav.setId(link.id() + "-nav");
            sideNav.addItem(item);
            yield sideNav;
        }
        };
    }
}
