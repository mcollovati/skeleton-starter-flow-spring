package org.vaadin.example;

import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.flow.component.breadcrumbs.Breadcrumbs;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.router.RouterLink;

/**
 * Clicks every link of {@link ChangingLinksView} through its tester.
 * {@link ChangingLinksViewIT} checks the same expectations in a browser.
 */
@SpringBootTest
class ChangingLinksViewTest extends SpringBrowserlessTest {

    static Stream<Arguments> links() {
        return Stream.of(ChangingLinksView.Type.values())
                .flatMap(type -> Stream.of(ChangingLinksView.Change.values())
                        .map(change -> Arguments.of(type, change)));
    }

    @ParameterizedTest
    @MethodSource("links")
    void click_listenerChangesLink_clickedLinkFollowed(
            ChangingLinksView.Type type, ChangingLinksView.Change change) {
        navigate(ChangingLinksView.class);
        String id = ChangingLinksView.id(type, change);

        switch (type) {
        case ANCHOR -> test(find(Anchor.class).id(id)).click();
        case BREADCRUMBS ->
            test(find(Breadcrumbs.class).id(id + "-parent")).clickItem(id);
        case SIDE_NAV ->
            test(find(SideNav.class).id(id + "-parent")).clickItem(id);
        case ROUTER_LINK -> test(find(RouterLink.class).id(id)).click();
        }

        Assertions.assertInstanceOf(OtherView.class, getCurrentView());
    }
}
