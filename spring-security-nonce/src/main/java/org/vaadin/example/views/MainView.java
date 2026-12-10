package org.vaadin.example.views;

import org.springframework.core.env.Environment;
import org.vaadin.example.security.Cases;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * The page every case opens. It only works when the scripts of the page run:
 * the button makes a round trip to the server.
 */
@Route("")
@RouteAlias(Cases.NO_POLICY_PATH)
@AnonymousAllowed
public class MainView extends VerticalLayout {

    public MainView(Environment environment) {
        add(new H1("CSP case: "
                + String.join(",", environment.getActiveProfiles())));

        Span result = new Span();
        result.setId("round-trip-result");
        Button button = new Button("Round trip",
                e -> result.setText("The server answered"));
        button.setId("round-trip");
        add(new Paragraph(button, result));

        // JavaScript from a string. The PR says it stays blocked by the
        // configurer policy in the warn and off modes
        Span stringJsResult = new Span();
        stringJsResult.setId("string-js-result");
        Button stringJs = new Button("executeJs(String)", e -> {
            try {
                getElement().executeJs(
                        "document.body.dataset.stringJs = 'ran'");
                stringJsResult.setText("sent");
            } catch (RuntimeException ex) {
                stringJsResult.setText("refused: " + ex.getMessage());
            }
        });
        stringJs.setId("string-js");
        add(new Paragraph(stringJs, stringJsResult));

        // Another origin than localhost: only allowed by the img-src source
        // that the configurer-custom case adds
        String port = environment.getProperty("local.server.port", "8080");
        Image image = new Image("http://127.0.0.1:" + port + "/icons/icon.png",
                "Image from 127.0.0.1");
        image.setId("cross-origin-image");
        image.setWidth("48px");
        add(new Paragraph(new Span("Image from another origin: "), image));

        add(new Paragraph(new Anchor("private", "A view that needs a login"),
                new Span(" (user / user)")));
        add(new Paragraph(new Anchor("api/hello", "/api/hello (REST)")));
        add(new Paragraph(new Anchor(Cases.NO_POLICY_PATH, "/" + Cases.NO_POLICY_PATH
                + " (no policy in the configurer-matcher case)")));
    }
}
