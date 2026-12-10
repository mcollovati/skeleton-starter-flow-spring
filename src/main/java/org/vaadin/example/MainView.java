package org.vaadin.example;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

/**
 * Three cases for the manual Function/eval() overrides on 25.4. Each result
 * is written to a span with an id, so a headless browser can read it.
 */
@Route
@JsModule("./content-security-policy.js")
public class MainView extends VerticalLayout {

    public MainView() {
        // 1. A string that the server sends with executeJs()
        Span execResult = result("exec-result");
        Button exec = new Button("executeJs string", e -> {
            try {
                getElement().executeJs("return 'executeJs ok ' + $0", 1)
                        .then(String.class, execResult::setText,
                                error -> execResult
                                        .setText("client error: " + error));
            } catch (RuntimeException ex) {
                execResult.setText(
                        "server threw: " + ex.getClass().getSimpleName());
            }
        });
        exec.setId("exec");

        // 2. An event data expression that the server sends as a string
        Span eventResult = result("event-result");
        Div clickMe = new Div("Click for event data");
        clickMe.setId("event");
        try {
            clickMe.getElement()
                    .addEventListener("click",
                            e -> eventResult.setText("event data "
                                    + e.getEventData().get("event.button")))
                    .addEventData("event.button");
        } catch (RuntimeException ex) {
            eventResult.setText(
                    "server threw: " + ex.getClass().getSimpleName());
        }

        // 3. The frontend file of an add-on that compiles strings itself
        Span addonResult = result("addon-result");
        Button addon = new Button("add-on frontend code",
                e -> getUI().get().getPage().executeModuleJs(AddonJs.class)
                        .compute().then(addonResult::setText));
        addon.setId("addon");

        add(exec, execResult, clickMe, eventResult, addon, addonResult);
    }

    private static Span result(String id) {
        Span span = new Span("-");
        span.setId(id);
        return span;
    }
}
