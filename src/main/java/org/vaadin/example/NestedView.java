package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.router.Route;

@Route("nested")
public class NestedView extends CaseView {

    @Tag("nested-element")
    @JsModule("./nested-element.js")
    static class TestElement extends Component {
    }

    public NestedView() {
        super("Workaround: CSS imported by a nested module", "nested", false,
                new TestElement());
    }
}
