package org.vaadin.example;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.internal.MockPage;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.breadcrumbs.Breadcrumbs;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.router.RouteNotFoundError;

/**
 * Clicks every link of {@link HrefsView} through its tester.
 * {@link HrefsViewIT} checks the same expectations in a browser.
 */
@SpringBootTest
class HrefsViewTest extends SpringBrowserlessTest {

    @ParameterizedTest
    @EnumSource
    void click_behavesLikeTheBrowser(HrefCase link) {
        navigate(HrefsView.class);

        try {
            click(link);
        } catch (IllegalArgumentException e) {
            // A tester may report a link that the server cannot decode with
            // an exception, as the browser shows no other view for it
            if (!link.expected.equals(HrefCase.Constants.STAYS)) {
                throw e;
            }
        }

        Assertions.assertEquals(link.expected, describePage());
    }

    private String describePage() {
        if (((MockPage) UI.getCurrent().getPage())
                .getLastExternalNavigationURL() != null) {
            return HrefCase.Constants.EXTERNAL;
        }
        Component view = (Component) getCurrentView();
        if (view instanceof MainView) {
            return HrefCase.Constants.MAIN;
        }
        if (view instanceof HrefsView) {
            return HrefCase.Constants.STAYS;
        }
        if (view instanceof RouteNotFoundError) {
            return HrefCase.Constants.NOT_FOUND;
        }
        return view.getId().orElse(view.getClass().getSimpleName()) + ": "
                + view.getElement().getText();
    }

    private void click(HrefCase link) {
        switch (link.type) {
        case ANCHOR -> test(find(Anchor.class).id(link.id())).click();
        case SIDE_NAV -> test(find(SideNav.class).id(link.id() + "-nav"))
                .clickItem(link.id());
        case BREADCRUMBS -> test(
                find(Breadcrumbs.class).id(link.id() + "-trail"))
                .clickItem(link.id());
        }
    }
}
