package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.router.Route;

@Route("typescript")
public class TypeScriptView extends CaseView {

    @Tag("ts-element")
    @JsModule("./ts-element.ts")
    static class TestElement extends Component {
    }

    public TypeScriptView() {
        super("TypeScript module", "typescript", false,
                new TestElement());
    }
}
