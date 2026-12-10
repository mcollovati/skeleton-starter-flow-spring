package org.vaadin.example;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

/**
 * Each case writes its result to a span with an id, so a headless browser can
 * read it.
 */
@Route(layout = MainLayout.class)
public class MainView extends VerticalLayout {

    public MainView() {
        // A string that the server sends: throws in the strict mode, before
        // the overrides could see it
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

        // The frontend file of an add-on that compiles strings when called
        Span addonResult = result("addon-result");
        Button addon = new Button("add-on frontend code",
                e -> getUI().get().getPage().executeModuleJs(AddonJs.class)
                        .compute().then(addonResult::setText));
        addon.setId("addon");

        add(new RouteAddon(), exec, execResult, addon, addonResult);
    }

    private static Span result(String id) {
        Span span = new Span("-");
        span.setId(id);
        return span;
    }
}
