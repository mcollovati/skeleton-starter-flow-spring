package org.vaadin.example;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTester;

/**
 * Clicks every anchor of {@link AnchorsView} through {@code AnchorTester}.
 * {@link AnchorsViewIT} checks the same expectations in a browser.
 */
@SpringBootTest
class AnchorsViewTest extends SpringBrowserlessTest {

    @ParameterizedTest
    @EnumSource
    void click_behavesLikeTheBrowser(AnchorCase link) {
        navigate(AnchorsView.class);

        AnchorTester anchor = test(find(Anchor.class).id(link.id()));
        if (link == AnchorCase.LONE_PERCENT) {
            // The tester throws what the server only logs
            Assertions.assertThrows(IllegalArgumentException.class,
                    anchor::click);
        } else {
            anchor.click();
        }

        Component view = (Component) getCurrentView();
        String text = view instanceof AnchorsView anchors
                ? anchors.message.getText()
                : view.getElement().getText();
        Assertions.assertEquals(link.expectedView + ": " + link.expectedText,
                view.getId().orElse("") + ": " + text);
    }

    /** The same parameters as the view gets from a click on the anchor. */
    @Test
    void getQueryParameters_encodedQuery_decodedOnce() {
        navigate(AnchorsView.class);

        Assertions.assertEquals(AnchorCase.ENCODED_QUERY.expectedText,
                test(find(Anchor.class).id(AnchorCase.ENCODED_QUERY.id()))
                        .getQueryParameters().getParameters().toString());
    }
}
