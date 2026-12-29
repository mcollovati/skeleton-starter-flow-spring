package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.router.Route;

/**
 * The module imports CSS from the themes folder with ?inline and does not use
 * it. With the first version of the fix, the dev bundle was built on every
 * start.
 */
@Route("unused-theme")
public class UnusedThemeView extends CaseView {

    @Tag("unused-theme-element")
    @JsModule("./unused-theme-element.js")
    static class TestElement extends Component {
    }

    public UnusedThemeView() {
        super("CSS in the themes folder, imported but not used",
                "unused-theme", false, new TestElement());
    }
}
