package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.router.Route;

@Route("inline-then-plain")
public class InlineThenPlainView extends CaseView {

    @Tag("inline-then-plain")
    @JsModule("./inline-then-plain.js")
    @JsModule("./inline-then-plain-global.js")
    static class TestElement extends Component {
    }

    public InlineThenPlainView() {
        super("Same CSS: ?inline first, then plain import", "inline-then-plain", true,
                new TestElement());
    }
}
