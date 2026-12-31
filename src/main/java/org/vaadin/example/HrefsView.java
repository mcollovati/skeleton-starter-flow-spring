package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.breadcrumbs.Breadcrumbs;
import com.vaadin.flow.component.breadcrumbs.BreadcrumbsItem;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Route;

/** One link for each {@link HrefCase}. */
@Route("hrefs")
public class HrefsView extends VerticalLayout {

    public HrefsView() {
        setId("hrefs-view");
        for (HrefCase link : HrefCase.values()) {
            add(createLink(link));
        }
    }

    private static Component createLink(HrefCase link) {
        return switch (link.type) {
        case ANCHOR -> {
            Anchor anchor = new Anchor();
            anchor.setText(link.id());
            // Does not refuse any of the hrefs
            anchor.setUnsafeHref(link.href());
            anchor.setId(link.id());
            yield anchor;
        }
        case SIDE_NAV -> {
            SideNavItem item = new SideNavItem(link.id());
            item.setUnsafePath(link.href());
            item.setId(link.id());
            SideNav sideNav = new SideNav();
            sideNav.setId(link.id() + "-nav");
            sideNav.addItem(item);
            yield sideNav;
        }
        case BREADCRUMBS -> {
            BreadcrumbsItem item = new BreadcrumbsItem(link.id(), link.href());
            item.setId(link.id());
            Breadcrumbs breadcrumbs = new Breadcrumbs(Breadcrumbs.Mode.MANUAL);
            breadcrumbs.setId(link.id() + "-trail");
            breadcrumbs.add(item, new BreadcrumbsItem("Current"));
            yield breadcrumbs;
        }
        };
    }
}
