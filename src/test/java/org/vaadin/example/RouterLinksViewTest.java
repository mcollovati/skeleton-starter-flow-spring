package org.vaadin.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.internal.MockPage;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.VaadinSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Clicks the links of {@link RouterLinksView} through {@code RouterLinkTester}.
 * {@link RouterLinksViewIT} checks the same expectations in a browser.
 */
@SpringBootTest
class RouterLinksViewTest extends SpringBrowserlessTest {

    @BeforeEach
    void open() {
        navigate(RouterLinksView.class);
    }

    @Test
    void click_targetBlank_opensWindow() {
        click("new-window");

        assertInstanceOf(RouterLinksView.class, getCurrentView());
        assertEquals("other", ((MockPage) UI.getCurrent().getPage())
                .getExternalNavigationURL("_blank"));
    }

    @Test
    void click_encodedQuery_decodedOnce() {
        click("encoded-query");

        assertEquals("{q=[a&b]}",
                assertInstanceOf(QueryView.class, getCurrentView()).getText());
    }

    @Test
    void click_plainListener_calledAndLinkFollowed() {
        click("listener-plain");

        assertInstanceOf(OtherView.class, getCurrentView());
        assertListenerCalled("listener-plain");
    }

    @Test
    void click_componentClickListener_calledAndLinkFollowed() {
        click("component-listener");

        assertInstanceOf(OtherView.class, getCurrentView());
        assertListenerCalled("component-listener");
    }

    @Test
    void click_preventDefault_calledAndLinkNotFollowed() {
        click("listener-prevented");

        assertInstanceOf(RouterLinksView.class, getCurrentView());
        assertListenerCalled("listener-prevented");
    }

    private void click(String id) {
        test(find(RouterLink.class).id(id)).click();
    }

    private void assertListenerCalled(String id) {
        assertEquals(id, VaadinSession.getCurrent()
                .getAttribute(ListenersView.CLICKED),
                "clicked link reported by the listener");
    }
}
