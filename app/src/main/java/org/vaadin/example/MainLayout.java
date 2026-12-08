package org.vaadin.example;

import org.vaadin.example.ecosystem.MoreAddonsView;
import org.vaadin.example.security.AdminView;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@AnonymousAllowed
public class MainLayout extends AppLayout {

    public MainLayout() {
        H1 title = new H1("Acme Inventory");
        title.getStyle().set("font-size", "1.2em").set("margin", "0 1em");
        addToNavbar(new DrawerToggle(), title);

        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Dashboard", DashboardView.class));
        nav.addItem(new SideNavItem("Products", ProductsView.class));
        nav.addItem(new SideNavItem("Components", ComponentsView.class));
        nav.addItem(new SideNavItem("Reports", ReportsView.class));
        nav.addItem(new SideNavItem("Add-ons", AddonsView.class));
        nav.addItem(new SideNavItem("More add-ons", MoreAddonsView.class));
        nav.addItem(new SideNavItem("Initializers", org.vaadin.example.initializers.InitializersView.class));
        nav.addItem(new SideNavItem("Admin", AdminView.class));
        addToDrawer(nav);
    }
}
