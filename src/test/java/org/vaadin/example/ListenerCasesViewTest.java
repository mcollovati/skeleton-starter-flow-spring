package org.vaadin.example;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.breadcrumbs.Breadcrumbs;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.VaadinSession;

/**
 * Clicks every link of {@link ListenerCasesView} through its tester.
 * {@link ListenerCasesViewIT} checks the same expectations in a browser.
 */
@SpringBootTest
class ListenerCasesViewTest extends SpringBrowserlessTest {

    @ParameterizedTest
    @EnumSource
    void click_behavesLikeTheBrowser(ListenerCase link) {
        navigate(ListenerCasesView.class);
        String id = link.id();
        SideNavItem group = link.isGroup() ? find(SideNavItem.class).id(id)
                : null;

        switch (link) {
        case BREADCRUMBS_CURRENT ->
            test(find(Breadcrumbs.class).id(id + "-parent")).clickItem(id);
        case SIDE_NAV_GROUP, SIDE_NAV_GROUP_PREVENTED ->
            test(find(SideNav.class).id(id + "-parent")).clickItem(id);
        case SIDE_NAV_NESTED ->
            test(find(SideNav.class).id(id + "-parent"))
                    .clickItem(id + "-group", id);
        case ROUTER_LINK_PARENT, ROUTER_LINK_PARENT_PREVENTED ->
            test(find(RouterLink.class).id(id)).click();
        default -> test(find(Anchor.class).id(id)).click();
        }

        Assertions.assertEquals(link.expectedView,
                ((Component) getCurrentView()).getId().orElse(""));
        Assertions.assertEquals(link.expectedClicked(), VaadinSession.getCurrent()
                .getAttribute(ListenersView.CLICKED),
                "clicked link reported by the listener");
        if (group != null) {
            Assertions.assertTrue(group.isExpanded(), "group is expanded");
        }
    }
}
