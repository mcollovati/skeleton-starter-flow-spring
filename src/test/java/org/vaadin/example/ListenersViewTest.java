package org.vaadin.example;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.internal.MockPage;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.breadcrumbs.Breadcrumbs;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.server.VaadinSession;

/**
 * Clicks every link of {@link ListenersView} through its tester.
 * {@link ListenersViewIT} checks the same expectations in a browser.
 */
@SpringBootTest
class ListenersViewTest extends SpringBrowserlessTest {

    @ParameterizedTest
    @EnumSource
    void click_plainListener_calledAndLinkFollowed(ListenerLink link) {
        String result = click(link, false);

        Assertions.assertEquals(switch (link) {
        case ANCHOR, BREADCRUMBS, SIDE_NAV ->
            "view=OtherView external=null window=null";
        case ANCHOR_EXTERNAL, ANCHOR_ROUTER_IGNORE ->
            "view=ListenersView external=" + link.href + " window=null";
        case ANCHOR_BLANK ->
            "view=ListenersView external=null window=" + link.href;
        case ANCHOR_DOWNLOAD ->
            "view=ListenersView external=null window=null";
        }, result);
        if (link.checkPlainListener) {
            assertListenerCalled(link, false);
        }
    }

    @ParameterizedTest
    @EnumSource
    void click_preventDefault_calledAndLinkNotFollowed(ListenerLink link) {
        String result = click(link, true);

        Assertions.assertEquals("view=ListenersView external=null window=null",
                result);
        assertListenerCalled(link, true);
    }

    private String click(ListenerLink link, boolean preventDefault) {
        navigate(ListenersView.class);
        String id = link.id(preventDefault);
        switch (link) {
        case BREADCRUMBS ->
            test(find(Breadcrumbs.class).id(id + "-parent")).clickItem(id);
        case SIDE_NAV ->
            test(find(SideNav.class).id(id + "-parent")).clickItem(id);
        default -> test(find(Anchor.class).id(id)).click();
        }
        MockPage page = (MockPage) UI.getCurrent().getPage();
        return "view=" + getCurrentView().getClass().getSimpleName()
                + " external=" + page.getLastExternalNavigationURL()
                + " window=" + page.getExternalNavigationURL("_blank");
    }

    private void assertListenerCalled(ListenerLink link,
            boolean preventDefault) {
        Assertions.assertEquals(link.id(preventDefault), VaadinSession
                .getCurrent().getAttribute(ListenersView.CLICKED),
                "clicked link reported by the listener");
    }
}
