package org.vaadin.example;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.internal.MockPage;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.routerlink.RouterLinkTester;
import com.vaadin.flow.router.RouterLink;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Follows every link of {@link RouterLinkCasesView} through
 * {@code RouterLinkTester}. {@link RouterLinkCasesViewIT} checks the same
 * expectations for a click in a browser.
 */
@SpringBootTest
class RouterLinkCasesViewTest extends SpringBrowserlessTest {

    @BeforeEach
    void open() {
        navigate(RouterLinkCasesView.class);
    }

    @ParameterizedTest
    @EnumSource
    void click_behavesLikeTheBrowser(RouterLinkCase link) {
        tester(link).click();

        MockPage page = (MockPage) UI.getCurrent().getPage();
        if (link.result == RouterLinkCase.Result.ROUTED) {
            assertTargetViewShown(link);
        } else {
            assertInstanceOf(RouterLinkCasesView.class, getCurrentView());
        }
        if (link.result == RouterLinkCase.Result.PAGE_LOAD) {
            assertNotNull(page.getLastExternalNavigationURL());
        } else {
            assertNull(page.getLastExternalNavigationURL());
        }
        assertEquals(link.result == RouterLinkCase.Result.NEW_WINDOW ? 1 : 0,
                page.getOpenedWindows().size());
    }

    /** {@code navigate()} always goes through the router. */
    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "NO_ROUTE")
    void navigate_showsTargetView(RouterLinkCase link) {
        assertEquals(link.targetView, ((Component) tester(link).navigate())
                .getId().orElse(""));

        assertTargetViewShown(link);
        MockPage page = (MockPage) UI.getCurrent().getPage();
        assertNull(page.getLastExternalNavigationURL());
        assertEquals(Map.of(), page.getOpenedWindows());
    }

    private RouterLinkTester<RouterLink> tester(RouterLinkCase link) {
        return test(find(RouterLink.class).id(link.id()));
    }

    private void assertTargetViewShown(RouterLinkCase link) {
        Component view = (Component) getCurrentView();
        assertEquals(link.targetView, view.getId().orElse(""));
        if (link.targetText != null) {
            assertEquals(link.targetText, view.getElement().getText());
        }
    }
}
