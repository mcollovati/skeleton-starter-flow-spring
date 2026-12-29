package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.router.Route;

@Route("plain-then-inline")
public class PlainThenInlineView extends CaseView {

    @Tag("plain-then-inline")
    @JsModule("./plain-then-inline-global.js")
    @JsModule("./plain-then-inline.js")
    static class TestElement extends Component {
    }

    public PlainThenInlineView() {
        super("Same CSS: plain import first, then ?inline", "plain-then-inline", true,
                new TestElement());
    }
}
