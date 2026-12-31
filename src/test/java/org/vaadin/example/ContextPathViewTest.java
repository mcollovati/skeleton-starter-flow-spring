package org.vaadin.example;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.internal.MockPage;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.internal.CurrentInstance;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.server.VaadinServletService;

/**
 * Clicks every anchor of {@link ContextPathView} through {@code AnchorTester}.
 * The mocked request has no context path, so the test adds one.
 * {@link ContextPathViewIT} checks the same expectations in a browser.
 */
@SpringBootTest
class ContextPathViewTest extends SpringBrowserlessTest {

    /** Kept here, as {@code CurrentInstance} only has a weak reference. */
    private VaadinRequest requestWithContextPath;

    @ParameterizedTest
    @EnumSource
    void click_behavesLikeTheBrowser(ContextPathCase link) {
        navigate(ContextPathView.class);
        HttpServletRequest request = new HttpServletRequestWrapper(
                VaadinServletRequest.getCurrent()) {
            @Override
            public String getContextPath() {
                return ContextPathCase.CONTEXT_PATH;
            }
        };
        requestWithContextPath = new VaadinServletRequest(request,
                (VaadinServletService) VaadinServletService.getCurrent());
        CurrentInstance.set(VaadinRequest.class, requestWithContextPath);

        test(find(Anchor.class).id(link.id())).click();

        Assertions.assertEquals(
                link.opensOtherView ? "OtherView null"
                        : "ContextPathView " + link.href,
                getCurrentView().getClass().getSimpleName() + " "
                        + ((MockPage) UI.getCurrent().getPage())
                                .getLastExternalNavigationURL());
    }
}
