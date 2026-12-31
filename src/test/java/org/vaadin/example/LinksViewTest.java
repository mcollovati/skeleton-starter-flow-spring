package org.vaadin.example;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.internal.MockPage;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.breadcrumbs.Breadcrumbs;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.sidenav.SideNav;

/**
 * Clicks every link of {@link LinksView} through its tester.
 * {@link LinksViewIT} checks the same expectations in a browser.
 */
@SpringBootTest
class LinksViewTest extends SpringBrowserlessTest {

    @BeforeEach
    void open() {
        navigate(LinksView.class);
    }

    @ParameterizedTest
    @EnumSource
    void click_behavesLikeTheBrowser(LinkCase link) {
        String href = link.href();

        click(link);

        MockPage page = (MockPage) UI.getCurrent().getPage();
        String actual = "view=" + getCurrentView().getClass().getSimpleName()
                + " external=" + page.getLastExternalNavigationURL()
                + " window=" + page.getExternalNavigationURL("_blank");
        String expected = switch (link.expected) {
        case ROUTES_TO_OTHER -> "view=OtherView external=null window=null";
        case ROUTES_TO_ROOT -> "view=MainView external=null window=null";
        case LEAVES_ROUTER -> "view=LinksView external=" + href
                + " window=null";
        case OPENS_WINDOW -> "view=LinksView external=null window=" + href;
        };
        Assertions.assertEquals(expected, actual);
    }

    /** {@code navigate()} returns a view, so it has to refuse these. */
    @ParameterizedTest
    @EnumSource(names = { "ANCHOR_EXTERNAL_ROOT", "ANCHOR_EXTERNAL_PATH",
            "ANCHOR_PROTOCOL_RELATIVE", "ANCHOR_MAILTO" })
    void navigate_externalAnchor_throws(LinkCase link) {
        Anchor anchor = find(Anchor.class).id(link.id());

        IllegalStateException exception = Assertions.assertThrows(
                IllegalStateException.class, () -> test(anchor).navigate());

        Assertions.assertEquals("Anchor leaves the application: " + link.href(),
                exception.getMessage());
    }

    private void click(LinkCase link) {
        switch (link.type) {
        case ANCHOR, ANCHOR_ROUTER_IGNORE, ANCHOR_BLANK ->
            test(find(Anchor.class).id(link.id())).click();
        case BREADCRUMBS -> test(find(Breadcrumbs.class).id(link.id() + "-trail"))
                .clickItem(link.id());
        case SIDE_NAV -> test(find(SideNav.class).id(link.id() + "-nav"))
                .clickItem(link.id());
        }
    }
}
