package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.breadcrumbs.Breadcrumbs;
import com.vaadin.flow.component.breadcrumbs.BreadcrumbsItem;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.dom.DomListenerRegistration;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.streams.DownloadHandler;

/** One link for each {@link ListenerCase}. */
@Route("listener-cases")
public class ListenerCasesView extends VerticalLayout {

    public ListenerCasesView() {
        setId("listener-cases-view");
        for (ListenerCase link : ListenerCase.values()) {
            addLink(link);
        }
    }

    private void addLink(ListenerCase link) {
        String id = link.id();
        switch (link) {
        case BREADCRUMBS_CURRENT -> {
            BreadcrumbsItem item = new BreadcrumbsItem(id);
            Breadcrumbs breadcrumbs = new Breadcrumbs(Breadcrumbs.Mode.MANUAL);
            breadcrumbs.setId(id + "-parent");
            breadcrumbs.add(new BreadcrumbsItem("Other", "other"), item);
            add(breadcrumbs);
            item.setId(id);
            addClickListener(item, id);
        }
        case ANCHOR_RESOURCE -> {
            Anchor anchor = new Anchor((DownloadHandler) event -> {
                event.attachment("file.txt");
                event.getOutputStream().write('x');
            }, id);
            anchor.setId(id);
            add(anchor);
            addClickListener(anchor, id);
        }
        case ANCHOR_PARENT, ANCHOR_PARENT_PREVENTED -> {
            Div parent = new Div(createAnchor(id));
            add(parent);
            DomListenerRegistration registration = addClickListener(parent,
                    id);
            if (link == ListenerCase.ANCHOR_PARENT_PREVENTED) {
                registration.preventDefault();
            }
        }
        case ANCHOR_REMOVED, ANCHOR_PARENT_REMOVED -> {
            Anchor anchor = createAnchor(id);
            Div parent = new Div(anchor);
            add(parent);
            Component removed = link == ListenerCase.ANCHOR_REMOVED ? anchor
                    : parent;
            anchor.getElement().addEventListener("click",
                    event -> removed.removeFromParent());
            addClickListener(parent, id);
        }
        case ANCHOR_PARENT_HIDDEN, ANCHOR_PARENT_DISABLED, ANCHOR_OPENS_DIALOG, ANCHOR_PROPAGATION_STOPPED -> {
            Anchor anchor = createAnchor(id);
            Div parent = new Div(anchor);
            add(parent);
            DomListenerRegistration registration = anchor.getElement()
                    .addEventListener("click", event -> {
                        switch (link) {
                        case ANCHOR_PARENT_HIDDEN -> parent.setVisible(false);
                        case ANCHOR_PARENT_DISABLED -> parent.setEnabled(false);
                        case ANCHOR_OPENS_DIALOG -> new Dialog("Dialog").open();
                        default -> {
                        }
                        }
                    });
            if (link == ListenerCase.ANCHOR_PROPAGATION_STOPPED) {
                registration.stopPropagation();
            }
            addClickListener(parent, id);
        }
        case ANCHOR_PARENT_TARGET_FILTER -> {
            Div parent = new Div(createAnchor(id));
            add(parent);
            addClickListener(parent, id)
                    .setFilterExpression(DomEventFilter.isTargetMatching("a"));
        }
        case ANCHOR_PARENT_CUSTOM_FILTER -> {
            Div parent = new Div(createAnchor(id));
            add(parent);
            addClickListener(parent, id).setFilterExpression(
                    JsSnippets.of(TagFilterJs.class).isTargetTag("a"));
        }
        case ANCHOR_PARENT_EXPRESSION_FILTER -> {
            Div parent = new Div(createAnchor(id));
            add(parent);
            addClickListener(parent, id)
                    .setFilter("event.target.localName === 'a'");
        }
        case ANCHOR_PARENT_PREVENTED_IF_TARGET -> {
            Div parent = new Div(createAnchor(id));
            add(parent);
            addClickListener(parent, id)
                    .setFilter("event.target.localName === 'a'")
                    .preventDefault();
        }
        case ANCHOR_PARENT_COMPONENT_LISTENER -> {
            Div parent = new Div(createAnchor(id));
            add(parent);
            parent.addClickListener(event -> VaadinSession.getCurrent()
                    .setAttribute(ListenersView.CLICKED, id));
        }
        case ROUTER_LINK_PARENT, ROUTER_LINK_PARENT_PREVENTED -> {
            RouterLink routerLink = new RouterLink(id, OtherView.class);
            routerLink.setId(id);
            Div parent = new Div(routerLink);
            add(parent);
            DomListenerRegistration registration = addClickListener(parent,
                    id);
            if (link == ListenerCase.ROUTER_LINK_PARENT_PREVENTED) {
                registration.preventDefault();
            }
        }
        case SIDE_NAV_NESTED -> {
            SideNavItem child = new SideNavItem(id, "other");
            child.setId(id);
            SideNavItem group = new SideNavItem(id + "-group");
            group.addItem(child);
            group.setExpanded(true);
            SideNav sideNav = new SideNav();
            sideNav.setId(id + "-parent");
            sideNav.addItem(group);
            add(sideNav);
            addClickListener(group, id);
        }
        case ANCHOR_LISTENER_NAVIGATES -> {
            Anchor anchor = createAnchor(id);
            add(anchor);
            addClickListener(anchor, id);
            anchor.getElement().addEventListener("click",
                    event -> UI.getCurrent().navigate(QueryView.class));
        }
        case SIDE_NAV_GROUP, SIDE_NAV_GROUP_PREVENTED -> {
            SideNavItem item = new SideNavItem(id);
            item.addItem(new SideNavItem("Child", "other"));
            SideNav sideNav = new SideNav();
            sideNav.setId(id + "-parent");
            sideNav.addItem(item);
            add(sideNav);
            item.setId(id);
            DomListenerRegistration registration = addClickListener(item, id);
            if (link == ListenerCase.SIDE_NAV_GROUP_PREVENTED) {
                registration.preventDefault();
            }
        }
        }
    }

    private static Anchor createAnchor(String id) {
        Anchor anchor = new Anchor("other", id);
        anchor.setId(id);
        return anchor;
    }

    /** Reports the call the same way as {@link ListenersView}. */
    private static DomListenerRegistration addClickListener(Component target,
            String id) {
        return target.getElement().addEventListener("click",
                event -> VaadinSession.getCurrent()
                        .setAttribute(ListenersView.CLICKED, id));
    }
}
